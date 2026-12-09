package traben.resource_explorer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;
import traben.resource_explorer.mixin.accessors.TextureManagerAccessor;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Texture helpers for 26.4+, where textures no longer keep a CPU side copy of their pixels.
 */
public final class RETextureUtil {

    /**
     * GPU textures registered by this mod, {@link ExternalTextureProvider} never closes these itself.
     */
    private static final Map<Identifier, TextureResources> OWNED_TEXTURES = new ConcurrentHashMap<>();

    private RETextureUtil() {
    }

    /**
     * Uploads the image to a new GPU texture registered under the identifier, replacing and closing any texture
     * this mod previously registered there. The caller keeps ownership of the image.
     * <p>
     * Must be called on the render thread.
     */
    public static void registerImage(Identifier identifier, NativeImage image) {
        RenderSystem.assertOnRenderThread();
        TextureResources texture = TextureResources.from2dImage(identifier::toString, image);
        Minecraft.getInstance().getTextureManager().registerProvider(identifier, new ExternalTextureProvider(texture));
        TextureResources old = OWNED_TEXTURES.put(identifier, texture);
        if (old != null) old.close();
    }

    /**
     * Writes the image into the GPU texture this mod registered under the identifier, if it is the same size,
     * otherwise registers a new texture.
     * <p>
     * Must be called on the render thread.
     */
    public static void updateImage(Identifier identifier, NativeImage image) {
        RenderSystem.assertOnRenderThread();
        TextureResources texture = OWNED_TEXTURES.get(identifier);
        if (texture != null && !texture.texture().isClosed()
                && texture.texture().getWidth(0) == image.getWidth()
                && texture.texture().getHeight(0) == image.getHeight()) {
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        } else {
            registerImage(identifier, image);
        }
    }

    /**
     * Releases a texture from the texture manager, closing it if this mod registered it.
     */
    public static void release(Identifier identifier) {
        RenderSystem.assertOnRenderThread();
        Minecraft.getInstance().getTextureManager().release(identifier);
        TextureResources old = OWNED_TEXTURES.remove(identifier);
        if (old != null) old.close();
    }

    /**
     * Registers a texture that first loads from the given resource instead of from the resource manager.
     * <p>
     * The explorer's resource search leaves the resource manager unable to find textures until the next resource
     * reload, so textures not yet registered can't load themselves through {@link TextureManager#getTexture}.
     * Does nothing if the identifier is already registered, so textures that may already be in use this frame
     * are never replaced and closed.
     */
    public static void registerFromResourceIfAbsent(Identifier identifier, Resource resource) {
        RenderSystem.assertOnRenderThread();
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        if (((TextureManagerAccessor) textureManager).getTextures().containsKey(identifier)) return;
        textureManager.registerProvider(identifier, new ResourceTextureProvider(resource));
    }

    /**
     * A {@link TextureProvider2d} that loads its first contents from a known resource, then reloads from the
     * resource manager like any other texture, so it stays correct after resource packs change.
     */
    private static final class ResourceTextureProvider extends TextureProvider2d {
        private @Nullable Resource initialResource;

        private ResourceTextureProvider(Resource initialResource) {
            this.initialResource = initialResource;
        }

        @Override
        public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
            Resource resource = initialResource;
            if (resource != null) {
                initialResource = null;
                return TextureContents.load(id -> Optional.of(resource), identifier);
            }
            return super.prepareState(resourceManager, identifier);
        }
    }

    /**
     * @return the {width, height} of the texture registered under the identifier, loading it if needed, else null
     */
    public static int @Nullable [] getTextureSize(Identifier identifier) {
        try {
            GpuTextureView view = Minecraft.getInstance().getTextureManager().getTexture(identifier).textureView();
            int mip = view.baseMipLevel();
            return new int[]{view.texture().getWidth(mip), view.texture().getHeight(mip)};
        } catch (Exception e) {
            ResourceExplorerClient.log("could not read texture size of " + identifier + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Reads a registered texture's pixels back off the GPU, for textures with no resource file to read instead,
     * such as atlases and textures generated at runtime.
     * <p>
     * Copying a texture into a buffer needs {@link GpuTexture#USAGE_COPY_SRC}, which vanilla's
     * {@link TextureResources#from2dImage} does not set. Such textures are first blitted into a temporary
     * copyable texture of the same size, sampling them like any other bound texture, then read back from that.
     * <p>
     * Must be called on the render thread. The future completes on the render thread once the GPU has finished the
     * copy, usually within a frame or two, and the caller owns the returned image.
     */
    public static CompletableFuture<NativeImage> readTextureFromGpu(Identifier identifier) {
        RenderSystem.assertOnRenderThread();
        GpuTexture blitTexture = null;
        GpuTextureView blitTextureView = null;
        GpuBuffer buffer = null;
        try {
            GpuTextureView sourceView = Minecraft.getInstance().getTextureManager().getTexture(identifier).textureView();
            GpuTexture source = sourceView.texture();
            if (source.getDepthOrLayers() != 1) {
                throw new IllegalStateException("cannot read back layered or cubemap texture " + identifier);
            }
            int sourceMip = sourceView.baseMipLevel();
            int width = source.getWidth(sourceMip);
            int height = source.getHeight(sourceMip);

            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();

            GpuTexture readTexture;
            int readMip;
            if ((source.usage() & GpuTexture.USAGE_COPY_SRC) != 0 && source.getFormat() == GpuFormat.RGBA8_UNORM) {
                readTexture = source;
                readMip = sourceMip;
            } else {
                blitTexture = device.createTexture(() -> "Resource Explorer read back " + identifier,
                        GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC,
                        GpuFormat.RGBA8_UNORM, width, height, 1, 1);
                blitTextureView = device.createTextureView(blitTexture);
                // a plain full screen copy, unblended and writing alpha, with matching sizes and nearest sampling each
                // output pixel takes exactly its source texel
                try (RenderPass pass = encoder.createRenderPass(() -> "Resource Explorer read back " + identifier,
                        RenderPassLayouts.COLOR_ONLY, blitTextureView)) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.TRACY_BLIT, pass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.setUniform("InSampler", sourceView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                    pass.draw(3, 1, 0, 0);
                }
                readTexture = blitTexture;
                readMip = 0;
            }

            int blockSize = readTexture.getFormat().blockSize();
            buffer = device.createBuffer(() -> "Resource Explorer read back " + identifier,
                    GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST, (long) width * height * blockSize);
            encoder.copyTextureToBuffer(readTexture, buffer, 0L, readMip);

            CompletableFuture<NativeImage> result = new CompletableFuture<>();
            final GpuBuffer finalBuffer = buffer;
            final GpuTexture finalBlitTexture = blitTexture;
            final GpuTextureView finalBlitTextureView = blitTextureView;
            RenderSystem.queueFencedTask(() -> {
                NativeImage image = null;
                try (GpuBufferSlice.MappedView read = finalBuffer.map(true, false)) {
                    image = new NativeImage(width, height, false);
                    for (int y = 0; y < height; y++) {
                        for (int x = 0; x < width; x++) {
                            image.setPixelABGR(x, y, read.data().getInt((x + y * width) * blockSize));
                        }
                    }
                    result.complete(image);
                } catch (Throwable e) {
                    if (image != null) image.close();
                    result.completeExceptionally(e);
                } finally {
                    closeReadBackResources(finalBuffer, finalBlitTextureView, finalBlitTexture);
                }
            });
            return result;
        } catch (Throwable e) {
            closeReadBackResources(buffer, blitTextureView, blitTexture);
            return CompletableFuture.failedFuture(e);
        }
    }

    private static void closeReadBackResources(@Nullable GpuBuffer buffer, @Nullable GpuTextureView view, @Nullable GpuTexture texture) {
        if (buffer != null) buffer.close();
        if (view != null) view.close();
        if (texture != null) texture.close();
    }
}
