package com.amaystrong.worldrulesmanager.client;

import com.amaystrong.worldrulesmanager.WorldRulesManagerMod;
import com.amaystrong.worldrulesmanager.rules.RuleMetadata.RuleInfo;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.forgespi.locating.IModFile;

/**
 * Automatically resolves icons for custom modded gamerules:
 * 1) Uses dedicated built-in #7 Bedrock UI Tile 256x256 icon if available,
 * 2) Otherwise finds the owning mod (via lang key ownership in en_us.json or modId/displayName prefix),
 *    reads the mod's real logo/icon from its JAR (mods.toml logoFile or fabric.mod.json icon or assets/<modid>/icon.png),
 *    and composites it seamlessly inside our #7 Bedrock Flat-3D UI Tile empty frame (empty_tile.png)!
 */
public final class ModIconResolver {

    private static final ResourceLocation EMPTY_TILE =
            new ResourceLocation(WorldRulesManagerMod.MODID, "textures/gui/rules/empty_tile.png");
    private static final ResourceLocation FALLBACK_ICON =
            new ResourceLocation(WorldRulesManagerMod.MODID, "textures/gui/rules/doweathercycle.png");

    private static boolean indexed = false;
    private static final Map<String, IModInfo> RULE_OWNER_BY_LANG = new HashMap<>();
    private static final Map<String, ResourceLocation> RESOLVED_RULE_ICONS = new HashMap<>();
    private static final Map<String, ResourceLocation> COMPOSITED_MOD_ICONS = new HashMap<>();
    private static final Map<String, String> RESOLVED_MOD_NAMES = new HashMap<>();

    public static ResourceLocation resolveIcon(RuleInfo info) {
        ResourceLocation cached = RESOLVED_RULE_ICONS.get(info.id);
        if (cached != null) {
            return cached;
        }

        Minecraft mc = Minecraft.getInstance();
        // 1. Check if we ship a dedicated 256x256 #7 Bedrock UI Tile PNG for this ruleId
        if (mc.getResourceManager().getResource(info.dedicatedIcon).isPresent()) {
            RESOLVED_RULE_ICONS.put(info.id, info.dedicatedIcon);
            return info.dedicatedIcon;
        }

        // 2. Otherwise dynamically discover the owning mod & composite its real mod icon inside empty_tile.png
        ensureIndexed();
        IModInfo owner = findOwningMod(info.id);
        if (owner != null) {
            RESOLVED_MOD_NAMES.put(info.id, owner.getDisplayName());
            ResourceLocation modTex = getOrBuildCompositedModIcon(owner);
            if (modTex != null) {
                RESOLVED_RULE_ICONS.put(info.id, modTex);
                return modTex;
            }
        }

        ResourceLocation fallback = mc.getResourceManager().getResource(EMPTY_TILE).isPresent() ? EMPTY_TILE : FALLBACK_ICON;
        RESOLVED_RULE_ICONS.put(info.id, fallback);
        return fallback;
    }

    public static String getOwningModName(String ruleId) {
        ensureIndexed();
        String cached = RESOLVED_MOD_NAMES.get(ruleId);
        if (cached != null) {
            return cached;
        }
        IModInfo owner = findOwningMod(ruleId);
        if (owner != null) {
            RESOLVED_MOD_NAMES.put(ruleId, owner.getDisplayName());
            return owner.getDisplayName();
        }
        return null;
    }

    private static void ensureIndexed() {
        if (indexed) return;
        indexed = true;

        try {
            for (IModInfo mod : ModList.get().getMods()) {
                String modId = mod.getModId();
                if ("minecraft".equals(modId) || "forge".equals(modId) || WorldRulesManagerMod.MODID.equals(modId)) {
                    continue;
                }
                IModFileInfo fileInfo = mod.getOwningFile();
                if (fileInfo == null || fileInfo.getFile() == null) continue;
                IModFile modFile = fileInfo.getFile();

                // Check assets/<modId>/lang/en_us.json for "gamerule.<ruleId>" keys
                Path langPath = modFile.findResource("assets", modId, "lang", "en_us.json");
                if (langPath != null && Files.exists(langPath)) {
                    try (InputStream is = Files.newInputStream(langPath);
                         InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                        JsonElement el = JsonParser.parseReader(reader);
                        if (el.isJsonObject()) {
                            JsonObject obj = el.getAsJsonObject();
                            for (String key : obj.keySet()) {
                                if (key.startsWith("gamerule.") && !key.endsWith(".description")) {
                                    String ruleName = key.substring("gamerule.".length());
                                    if (!ruleName.contains(".")) {
                                        RULE_OWNER_BY_LANG.putIfAbsent(ruleName, mod);
                                    }
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception e) {
            WorldRulesManagerMod.LOGGER.warn("[WorldRulesManager] Failed indexing mod gamerule lang keys", e);
        }
    }

    private static IModInfo findOwningMod(String ruleId) {
        IModInfo byLang = RULE_OWNER_BY_LANG.get(ruleId);
        if (byLang != null) {
            return byLang;
        }

        String lowRule = ruleId.toLowerCase(Locale.ROOT);
        IModInfo best = null;
        int bestLen = 0;

        for (IModInfo mod : ModList.get().getMods()) {
            String modId = mod.getModId().toLowerCase(Locale.ROOT);
            if ("minecraft".equals(modId) || "forge".equals(modId) || WorldRulesManagerMod.MODID.equals(modId)) {
                continue;
            }
            String cleanMod = modId.replace("_", "").replace("-", "");
            if (cleanMod.length() >= 3 && (lowRule.startsWith(cleanMod) || lowRule.contains(cleanMod))) {
                if (cleanMod.length() > bestLen) {
                    best = mod;
                    bestLen = cleanMod.length();
                }
            }
        }
        return best;
    }

    private static ResourceLocation getOrBuildCompositedModIcon(IModInfo mod) {
        String modId = mod.getModId();
        if (COMPOSITED_MOD_ICONS.containsKey(modId)) {
            return COMPOSITED_MOD_ICONS.get(modId);
        }

        IModFileInfo fileInfo = mod.getOwningFile();
        if (fileInfo == null || fileInfo.getFile() == null) {
            return null;
        }
        IModFile modFile = fileInfo.getFile();
        Path iconPath = findModIconPath(mod, modFile);
        if (iconPath == null || !Files.exists(iconPath)) {
            return null;
        }

        Minecraft mc = Minecraft.getInstance();
        try (InputStream logoStream = Files.newInputStream(iconPath);
             NativeImage rawLogo = NativeImage.read(logoStream)) {

            NativeImage canvas = loadEmptyTileOrCreate();
            int cw = canvas.getWidth();
            int ch = canvas.getHeight();

            // Fit mod logo cleanly inside the inner slate-blue #7 tile area (~54% of 256x256 = 138x138)
            int targetBox = Math.round(Math.min(cw, ch) * 0.54f);
            int lw = rawLogo.getWidth();
            int lh = rawLogo.getHeight();
            float scale = Math.min((float) targetBox / Math.max(1, lw), (float) targetBox / Math.max(1, lh));
            int dw = Math.max(1, Math.round(lw * scale));
            int dh = Math.max(1, Math.round(lh * scale));
            int ox = (cw - dw) / 2;
            int oy = (ch - dh) / 2;

            // Area/bilinear resample onto canvas with alpha blending
            for (int dy = 0; dy < dh; dy++) {
                float sy0 = (dy / (float) dh) * lh;
                float sy1 = ((dy + 1) / (float) dh) * lh;
                int iy0 = Math.max(0, (int) Math.floor(sy0));
                int iy1 = Math.min(lh - 1, (int) Math.ceil(sy1) - 1);
                if (iy1 < iy0) iy1 = iy0;

                for (int dx = 0; dx < dw; dx++) {
                    float sx0 = (dx / (float) dw) * lw;
                    float sx1 = ((dx + 1) / (float) dw) * lw;
                    int ix0 = Math.max(0, (int) Math.floor(sx0));
                    int ix1 = Math.min(lw - 1, (int) Math.ceil(sx1) - 1);
                    if (ix1 < ix0) ix1 = ix0;

                    long rSum = 0, gSum = 0, bSum = 0, aSum = 0, cnt = 0;
                    for (int sy = iy0; sy <= iy1; sy++) {
                        for (int sx = ix0; sx <= ix1; sx++) {
                            int abgr = rawLogo.getPixelRGBA(sx, sy);
                            int a = (abgr >>> 24) & 0xFF;
                            int b = (abgr >>> 16) & 0xFF;
                            int g = (abgr >>> 8) & 0xFF;
                            int r = abgr & 0xFF;
                            aSum += a;
                            rSum += r * a;
                            gSum += g * a;
                            bSum += b * a;
                            cnt++;
                        }
                    }
                    if (cnt == 0 || aSum == 0) continue;
                    int sa = (int) (aSum / cnt);
                    int sr = (int) (rSum / aSum);
                    int sg = (int) (gSum / aSum);
                    int sb = (int) (bSum / aSum);

                    int dstAbgr = canvas.getPixelRGBA(ox + dx, oy + dy);
                    int dr = dstAbgr & 0xFF;
                    int dg = (dstAbgr >>> 8) & 0xFF;
                    int db = (dstAbgr >>> 16) & 0xFF;

                    float alpha = sa / 255.0f;
                    int outR = Math.min(255, Math.round(sr * alpha + dr * (1.0f - alpha)));
                    int outG = Math.min(255, Math.round(sg * alpha + dg * (1.0f - alpha)));
                    int outB = Math.min(255, Math.round(sb * alpha + db * (1.0f - alpha)));
                    int outAbgr = (0xFF << 24) | (outB << 16) | (outG << 8) | outR;
                    canvas.setPixelRGBA(ox + dx, oy + dy, outAbgr);
                }
            }

            DynamicTexture dyn = new DynamicTexture(canvas);
            dyn.setFilter(true, false);
            String safeId = modId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
            ResourceLocation dynLoc = mc.getTextureManager().register("wrm_modicon_" + safeId, dyn);
            COMPOSITED_MOD_ICONS.put(modId, dynLoc);
            return dynLoc;
        } catch (Exception e) {
            WorldRulesManagerMod.LOGGER.warn("[WorldRulesManager] Failed compositing icon for mod {}", modId, e);
            return null;
        }
    }

    private static NativeImage loadEmptyTileOrCreate() {
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> res = mc.getResourceManager().getResource(EMPTY_TILE);
        if (res.isPresent()) {
            try (InputStream is = res.get().open()) {
                return NativeImage.read(is);
            } catch (Exception ignored) {
            }
        }
        NativeImage fallback = new NativeImage(256, 256, false);
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                fallback.setPixelRGBA(x, y, 0xFF3F3226); // ABGR #26323F
            }
        }
        return fallback;
    }

    private static Path findModIconPath(IModInfo mod, IModFile modFile) {
        // 1. Forge mods.toml logoFile
        Optional<String> logoOpt = mod.getLogoFile();
        if (logoOpt.isPresent() && !logoOpt.get().isBlank()) {
            Path p = modFile.findResource(logoOpt.get().split("/"));
            if (p != null && Files.exists(p)) return p;
        }

        // 2. Fabric fabric.mod.json "icon" (for Sinytra Connector mods!)
        Path fabricJson = modFile.findResource("fabric.mod.json");
        if (fabricJson != null && Files.exists(fabricJson)) {
            try (InputStream is = Files.newInputStream(fabricJson);
                 InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
                if (obj.has("icon")) {
                    JsonElement ic = obj.get("icon");
                    String iconStr = null;
                    if (ic.isJsonPrimitive()) {
                        iconStr = ic.getAsString();
                    } else if (ic.isJsonObject()) {
                        JsonObject sizes = ic.getAsJsonObject();
                        for (String k : sizes.keySet()) {
                            iconStr = sizes.get(k).getAsString();
                        }
                    }
                    if (iconStr != null && !iconStr.isBlank()) {
                        Path p = modFile.findResource(iconStr.split("/"));
                        if (p != null && Files.exists(p)) return p;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        // 3. Common fallback locations inside JAR
        String modId = mod.getModId();
        String[][] candidates = {
                {"assets", modId, "icon.png"},
                {"assets", modId, "logo.png"},
                {"icon.png"},
                {"logo.png"}
        };
        for (String[] cand : candidates) {
            Path p = modFile.findResource(cand);
            if (p != null && Files.exists(p)) return p;
        }
        return null;
    }

    private ModIconResolver() {}
}
