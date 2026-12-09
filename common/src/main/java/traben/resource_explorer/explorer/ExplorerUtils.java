package traben.resource_explorer.explorer;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import traben.resource_explorer.REConfig;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.explorer.display.ExplorerScreen;
import traben.resource_explorer.explorer.display.detail.entries.SimpleTextDisplayEntry;
import traben.resource_explorer.explorer.display.resources.entries.ExplorerDetailsEntry;
import traben.resource_explorer.explorer.display.resources.entries.ResourceEntry;
import traben.resource_explorer.explorer.display.resources.entries.ResourceFileEntry;
import traben.resource_explorer.explorer.display.resources.entries.ResourceFolderEntry;
import traben.resource_explorer.explorer.stats.ExplorerStats;
import traben.resource_explorer.mixin.accessors.TextureManagerAccessor;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Future;
import java.util.function.Function;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

public abstract class ExplorerUtils {

    // Mth.clamp was removed in 26.4, Math.clamp throws when max < min so keep the old lenient behaviour
    public static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }
    public static final Identifier ICON_FILE_BUILT = Identifier.parse("resource_explorer:textures/file_built.png");
    public static final Identifier ICON_FOLDER_BUILT = Identifier.parse("resource_explorer:textures/folder_built.png");
    public static final Identifier ICON_FOLDER = Identifier.parse("resource_explorer:textures/folder.png");
    public static final Identifier ICON_FOLDER_OPEN = Identifier.parse("resource_explorer:textures/folder_open.png");
    public static final Identifier ICON_FOLDER_BACK = Identifier.parse("resource_explorer:textures/folder_back.png");
    public static final Identifier ICON_FILE_PNG = Identifier.parse("resource_explorer:textures/file_png.png");
    public static final Identifier ICON_FILE_TEXT = Identifier.parse("resource_explorer:textures/file_text.png");
    public static final Identifier ICON_FILE_PROPERTY = Identifier.parse("resource_explorer:textures/file_property.png");
    public static final Identifier ICON_FILE_OGG = Identifier.parse("resource_explorer:textures/file_ogg.png");
    public static final Identifier ICON_FILE_UNKNOWN = Identifier.parse("resource_explorer:textures/file_unknown.png");
    public static final Identifier ICON_FOLDER_MOJANG = Identifier.parse("resource_explorer:textures/folder_mojang.png");
    public static final Identifier ICON_FOLDER_OPTIFINE = Identifier.parse("resource_explorer:textures/folder_optifine.png");
    public static final Identifier ICON_FOLDER_ETF = Identifier.parse("resource_explorer:textures/folder_etf.png");
    public static final Identifier ICON_FOLDER_EMF = Identifier.parse("resource_explorer:textures/folder_emf.png");
    public static final Identifier ICON_FOLDER_CORNER = Identifier.parse("resource_explorer:textures/folder_corner.png");
    public static final Identifier ICON_FILE_BLANK = Identifier.parse("resource_explorer:textures/file_blank.png");
    public static final Identifier ICON_FILE_JSON = Identifier.parse("resource_explorer:textures/file_json.png");
    public static final Identifier ICON_FOLDER_UP = Identifier.parse("resource_explorer:textures/folder_up.png");
    public static final Identifier ICON_FOLDER_UP_SELECTED = Identifier.parse("resource_explorer:textures/folder_up_selected.png");
    public static final Identifier ICON_FILE_ZIP = Identifier.parse("resource_explorer:textures/file_zip.png");
    public static final Identifier ICON_FILE_JEM = Identifier.parse("resource_explorer:textures/file_jem.png");
    public static final Identifier ICON_HAS_META = Identifier.parse("resource_explorer:textures/has_meta.png");
    public static final Identifier ICON_FOLDER_FABRIC = Identifier.parse("resource_explorer:textures/folder_fabric.png");
    public static final Identifier ICON_FOLDER_PNG = Identifier.parse("resource_explorer:textures/folder_png.png");
    public static final Identifier ICON_FOLDER_OGG = Identifier.parse("resource_explorer:textures/folder_ogg.png");
    public static final Identifier ICON_MOD = Identifier.parse("resource_explorer:textures/icon.png");

    public static final String SEARCH_KEY = "resource_explorer$search";
    private static final List<String> searchedExceptions = new ArrayList<>();
    private static boolean isSearching = false;

    public static boolean isSearching() {
        return isSearching;
    }

    /**
     * performs a search of all loaded packs and returns the root namespace level directory for the explorer to navigate from
     * This search 'breaks' the minecraft resource system (explained below) and all screens and tasks that utilise this should trigger a
     * full resource reload upon completion, As all Resource Explorer screens do, as well as handle their texture usage accordingly.
     * <p>
     * It seems this searching method specifically 'breaks' the resource system in a way that makes it so all textures not
     * already registered to the TextureManager will no longer automatically register upon attempts to use the texture.
     * I.E if "cobblestone.png" is not already registered prior to this search, it will resolve to an error texture if used.
     * While in this 'broken' state this issue can be rectified where required by manually registering the texture to the TextureManager before usage.
     * If a resource reload is not triggered upon closing the screen, the resource system will remain in this 'broken' state.
     *
     * @return a list of all namespace folders or a singleton list containing the failure context
     */
    public static LinkedList<ResourceEntry> getResourceFolderRoot() {
        try {
            isSearching = true;
            searchedExceptions.clear();

            ObjectLinkedOpenHashSet<ResourceFileEntry> allFilesList = new ObjectLinkedOpenHashSet<>();

            boolean print = REConfig.getInstance().logFullFileTree;

            if (print) {
                ResourceExplorerClient.log("/START/");
                ResourceExplorerClient.log("/START/READ/");
            }

            //perform vanilla search with placeholder string that will trigger a blanket resource search
            // zip resource-packs specifically do not allow empty search strings
            try {
                Map<Identifier, Resource> resourceMap = Minecraft.getInstance().getResourceManager().listResources(SEARCH_KEY, (id) -> true);
                resourceMap.forEach((k, v) -> allFilesList.add(new ResourceFileEntry(k, v)));

            } catch (Exception ignored) {
                //the method I use to explore all resources will cause an exception once at the end of the resource list as I need to search for blank file names
            }

            //fabric mod resources allow direct blank searches so catch those too
            try {
                Map<Identifier, Resource> resourceMap2 = Minecraft.getInstance().getResourceManager().listResources("", (id) -> true);
                resourceMap2.forEach((k, v) -> allFilesList.add(new ResourceFileEntry(k, v)));
            } catch (Exception ignored) {
            }


            //search for generated texture assets
            // 26.4+ textures keep no CPU side pixels, sizes and pixels are read from the GPU texture when needed
            for (Identifier textureId : List.copyOf(((TextureManagerAccessor) Minecraft.getInstance().getTextureManager()).getTextures().keySet())) {
                allFilesList.add(ResourceFileEntry.ofTexture(textureId));
            }


            if (print) {
                ResourceExplorerClient.log("/END/READ/");
                ResourceExplorerClient.log("/START/FOLDER_SORT/");
            }
            Set<String> namespaces = Minecraft.getInstance().getResourceManager().getNamespaces();

            LinkedList<ResourceFolderEntry> namesSpaceFoldersRoot = new LinkedList<>();
            Map<String, ResourceFolderEntry> namespaceFolderMap = new HashMap<>();

            LinkedList<ResourceFolderEntry> fabricApiFolders = new LinkedList<>();

            ResourceFolderEntry minecraftFolder = new ResourceFolderEntry("minecraft");
            namespaceFolderMap.put("minecraft", minecraftFolder);
            namespaces.remove("minecraft");

            for (String nameSpace :
                    namespaces) {
                ResourceFolderEntry namespaceFolder = new ResourceFolderEntry(nameSpace);

                if ("fabric".equals(nameSpace) || nameSpace.matches("(fabric-.*|renderer-registries)(renderer|api|-v\\d).*")) {
                    fabricApiFolders.add(namespaceFolder);
                } else {
                    namesSpaceFoldersRoot.addLast(namespaceFolder);
                }
                namespaceFolderMap.put(nameSpace, namespaceFolder);

            }
            //fabric api all in 1
            if (!fabricApiFolders.isEmpty()) {
                namesSpaceFoldersRoot.addFirst(new ResourceFolderEntry.FabricApi(fabricApiFolders));
            }
            //get filter
//            REConfig.REFileFilter filter = REConfig.getInstance().filterMode;

            //minecraft at the top
//            if (filter != REConfig.REFileFilter.ONLY_FROM_PACKS_NO_GENERATED)
            namesSpaceFoldersRoot.addFirst(minecraftFolder);

            //here allFilesAndFoldersRoot is only empty namespace directories

            ExplorerStats statistics = new ExplorerStats();

            //iterate over all files and give them folder structure
            for (ResourceFileEntry resourceFile :
                    allFilesList) {
//                if (filter.allows(resourceFile)) {
                String namespace = resourceFile.identifier.getNamespace();
                ResourceFolderEntry namespaceFolder = namespaceFolderMap.get(namespace);
                if (namespaceFolder == null) {
                    namespaceFolder = new ResourceFolderEntry(namespace);
                    namespaceFolderMap.put(namespace, namespaceFolder);
                    namesSpaceFoldersRoot.addLast(namespaceFolder);
                }
                namespaceFolder.addResourceFile(resourceFile, statistics);
                statistics.addEntryStatistic(resourceFile);//, true);
//                } else {
//                    statistics.addEntryStatistic(resourceFile, false);
//                }
            }

            if (print) {
                namesSpaceFoldersRoot.forEach(System.out::println);
                ResourceExplorerClient.log("/END/FOLDER_SORT/");
                ResourceExplorerClient.log("/END/");
            }

            ExplorerScreen.currentStats = statistics;
            //lets format with assets/ as a root

            ResourceFolderEntry assetsFolder = new ResourceFolderEntry("assets");
            namesSpaceFoldersRoot.forEach(assetsFolder::addSubFolder);

            LinkedList<ResourceEntry> root = new LinkedList<>();
            root.add(assetsFolder);
            insertFeedbackIfRequired(root, print);

            return root;
        } catch (Exception e) {
            e.printStackTrace();
            LinkedList<ResourceEntry> fail = new LinkedList<>();

            StringBuilder error = new StringBuilder(e.getMessage()).append("\n");
            for (StackTraceElement line : e.getStackTrace()) {
                error.append(line.toString()).append("\n");
            }
            addSearchException(error.toString());
            insertFeedbackIfRequired(fail, true);
            return fail;
        } finally {
            searchedExceptions.clear();
            isSearching = false;
        }
    }

    private static void insertFeedbackIfRequired(LinkedList<ResourceEntry> namesSpaceFoldersRoot, boolean print) {
        //insert feedback if there were any exceptions
        //or if the search returned no results
        boolean resultOnlyContainsEmptyMCFolder = namesSpaceFoldersRoot.size() == 1 && namesSpaceFoldersRoot.getFirst().isEmpty();
        if (resultOnlyContainsEmptyMCFolder || !searchedExceptions.isEmpty()) {
            StringBuilder feedbackMessage = new StringBuilder(Component.translatable("resource_explorer.explorer.feedback.info.header").getString());
            if (resultOnlyContainsEmptyMCFolder) {
                feedbackMessage.append(Component.translatable("resource_explorer.explorer.feedback.info.empty").getString());
                namesSpaceFoldersRoot.clear();
            } else {
                feedbackMessage.append(Component.translatable("resource_explorer.explorer.feedback.info.exceptions").getString());
            }
            feedbackMessage.append(Component.translatable("resource_explorer.explorer.feedback.info.exceptions_list").getString());
            searchedExceptions.forEach(s -> feedbackMessage.append(s).append("\n"));

            namesSpaceFoldersRoot.add(new ExplorerDetailsEntry(feedbackMessage.toString()));
            if (print) ResourceExplorerClient.log(feedbackMessage);
        }
    }

    public static void addSearchException(String exception) {
        String[] split = exception.split("\n");
        searchedExceptions.addAll(Arrays.asList(split));
        searchedExceptions.add("");
    }

    public static Future<?> task = null;

    public static boolean canExportToOutputPack() {
        return task == null || task.isDone();
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean tryExportToOutputPack(Runnable runnable) {
        if (!canExportToOutputPack()) {
            return false;
        }
        try {
            task = Util.ioPool().service().submit(runnable);
            return true;
        }catch (Exception e){
            ResourceExplorerClient.log("Exporting to output pack failed: " + e.getMessage());
            return false;
        }
    }


    @SuppressWarnings("ResultOfMethodCallIgnored")
    public static boolean outputResourceToPackInternal(Identifier identifier, Function<File, Boolean> saveResources/*REResourceFile reResourceFile*/) {
        //only save existing file resources
        if (saveResources == null)
            return false;

        Path resourcePackFolder = Minecraft.getInstance().getResourcePackDirectory();
        File thisPackFolder = new File(resourcePackFolder.toFile(), "resource_explorer/");

        if (validateOutputResourcePack(thisPackFolder)) {
            if (thisPackFolder.exists()) {
                File assets = new File(thisPackFolder, "assets");
                if (!assets.exists()) {
                    assets.mkdir();
                }
                File namespace = new File(assets, identifier.getNamespace());
                if (!namespace.exists()) {
                    namespace.mkdir();
                }
                String[] pathList = identifier.getPath().split("/");
                String file = pathList[pathList.length - 1];
                String directories = identifier.getPath().replace(file, "");
                File directoryFolder = new File(namespace, directories);
                if (!directoryFolder.exists()) {
                    directoryFolder.mkdirs();
                }
                if (directoryFolder.exists()) {

                    File outputFile = new File(directoryFolder, file);
                    if (outputFile.exists()) {
                        ResourceExplorerClient.log("Overwriting existing resource: " + identifier);
                    }

                    boolean saved = saveResources.apply(outputFile);
                    if (!saved) {
                        ResourceExplorerClient.log("Exporting resource file failed for: " + identifier);
                    }
                    return saved;
                }
            }
        }
        return false;
    }


    private static boolean validateOutputResourcePack(File packFolder) {
        if (!packFolder.exists()) {
            if (packFolder.mkdir()) {
                return validateOutputResourcePackMeta(packFolder);
            }
        } else {
            return validateOutputResourcePackMeta(packFolder);
        }
        return false;
    }

    private static final String OUTPUT_PACK_MCMETA = """
            {
            \t"pack": {
            \t\t"pack_format": 15,
            \t\t"supported_formats": [15, 64],
            \t\t"min_format": 15,
            \t\t"max_format": 999,
            \t\t"description": "Output folder for the Resource Explorer mod"
            \t}
            }""";



    private static boolean validateOutputResourcePackMeta(File packFolder) {
        File thisMetaFile = new File(packFolder, "pack.mcmeta");
        if (thisMetaFile.exists()) {
            return true;
        }
        try {
            FileWriter fileWriter = new FileWriter(thisMetaFile);
            fileWriter.write(OUTPUT_PACK_MCMETA);
            fileWriter.close();
            ResourceExplorerClient.log(" output resource-pack created.");
        } catch (IOException e) {
            ResourceExplorerClient.log(" output resource-pack not created.");
        }
        File thisIconFile = new File(packFolder, "pack.png");
        Optional<Resource> image = Minecraft.getInstance().getResourceManager().getResource(ICON_FOLDER_BUILT);
        if (image.isPresent()) {
            try {
                InputStream stream = image.get().open();
                NativeImage.read(stream).writeToFile(thisIconFile);
                ResourceExplorerClient.log(" output resource-pack icon created.");
            } catch (IOException e) {
                ResourceExplorerClient.log(" output resource-pack icon not created.");
            }
        }
        return thisMetaFile.exists();
    }

    public static class REExportContext {


        final Set<ResourceFileEntry.FileType> types = new HashSet<>();
        int vanillaCount = 0;
        int packCount = 0;
        int moddedCount = 0;
        int totalAttempted = 0;


        public REExportContext() {
        }

        public void sendLargeFolderWarning() {
            try {
                ToastManager toastManager = Minecraft.getInstance().gui.toastManager();
                toastManager.clear();
                SystemToast.addOrUpdate(toastManager, SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                        Component.translatable("resource_explorer.export_start.1"), Component.translatable("resource_explorer.export_start.2"));
            }catch (Exception ignored){}
        }

        public int getTotalExported() {
            return vanillaCount + packCount + moddedCount;
        }

        public int getTotalAttempted() {
            return totalAttempted;
        }

        public void tried(ResourceFileEntry file, boolean exported) {
            if (file.resource != null) {
                totalAttempted++;
                if (exported) {
                    types.add(file.fileType);
                    String packName = file.resource.sourcePackId();
                    if ("fabric".equals(packName) || "mod_resources".equals(packName)) {
                        moddedCount++;
                    } else if ("vanilla".equals(packName) &&
                            ("minecraft".equals(file.identifier.getNamespace()) || "realms".equals(file.identifier.getNamespace()))) {
                        vanillaCount++;
                    } else {
                        //mod a mod default resource or vanilla
                        packCount++;
                    }
                }
            }
        }

        public void showExportToast() {
            Component title;
            try {
                ToastManager toastManager = Minecraft.getInstance().gui.toastManager();
                toastManager.clear();
                boolean partially = getTotalAttempted() != getTotalExported() && totalAttempted != 1 && getTotalExported() != 0;
                title = partially ?
                        Component.nullToEmpty(Component.translatable("resource_explorer.export_warn.partial").getString()
                                .replace("#", String.valueOf(getTotalExported())).replace("$", String.valueOf(getTotalAttempted()))) :
                        Component.nullToEmpty(getTotalAttempted() == getTotalExported() ?
                                Component.translatable(ResourceExplorerClient.MOD_ID + ".export_warn").getString()
                                        .replace("#", String.valueOf(getTotalExported())) :
                                Component.translatable(ResourceExplorerClient.MOD_ID + ".export_warn.fail").getString()
                                        .replace("#", String.valueOf(getTotalExported())));

                SystemToast.addOrUpdate(toastManager, SystemToast.SystemToastId.PERIODIC_NOTIFICATION, title, getMessage());
            }catch (Exception e){
                title = Component.nullToEmpty("Export exception: "+e.getMessage());
            }

            if (ExplorerScreen.currentDisplay != null
                    && ExplorerScreen.currentDisplay.getFirstEntryOrNull() == SimpleTextDisplayEntry.exportWaitMessage) {
                //if the export wait message is still showing, replace it
                ExplorerScreen.currentDisplay.setSelectedEntry(new SimpleTextDisplayEntry(
                        Component.translatable("resource_explorer.export.complete.title").getString(),
                        title.getString(),
                        "-",
                        getMessage().getString()
                ));
            }
        }

        private Component getMessage() {
            if (getTotalExported() == 0) {
                return Component.translatable("resource_explorer.export_warn.none");
            }
            if (getTotalAttempted() == 1) {
                return Component.translatable(
                        packCount > 0 ?
                                "resource_explorer.export_warn.pack" :
                                moddedCount > 0 ?
                                        "resource_explorer.export_warn.mod" :
                                        "resource_explorer.export_warn.vanilla"
                );
            } else {
                return Component.translatable("resource_explorer.export_warn.all");
            }
        }

    }

    /**
     * Replacement for the removed {@code MultiLineLabel#renderLeftAligned}, keeps the explicit text color.
     */
    public static int renderLeftAligned(GuiGraphicsExtractor context, MultiLineLabel label, int x, int y, int lineHeight, int color) {
        final Font font = Minecraft.getInstance().font;
        final ActiveTextCollector base = context.textRenderer();
        return label.visitLines(TextAlignment.LEFT, x, y, lineHeight, new ActiveTextCollector() {
            @Override
            public Parameters defaultParameters() {
                return base.defaultParameters();
            }

            @Override
            public void defaultParameters(final Parameters newParameters) {
                base.defaultParameters(newParameters);
            }

            @Override
            public void accept(final TextAlignment alignment, final int anchorX, final int lineY, final Parameters parameters, final FormattedCharSequence text) {
                context.text(font, text, alignment.calculateLeft(anchorX, font.width(text)), lineY, color);
            }

            @Override
            public void acceptScrolling(final Component message, final int centerX, final int left, final int right, final int top, final int bottom, final Parameters parameters) {
                base.acceptScrolling(message, centerX, left, right, top, bottom, parameters);
            }
        });
    }
}
