package com.amaystrong.worldrulesmanager.client;

import com.amaystrong.worldrulesmanager.network.WrmNetwork;
import com.amaystrong.worldrulesmanager.rules.RuleMetadata;
import com.amaystrong.worldrulesmanager.rules.RuleMetadata.Category;
import com.amaystrong.worldrulesmanager.rules.RuleMetadata.Preset;
import com.amaystrong.worldrulesmanager.rules.RuleMetadata.RuleInfo;
import com.amaystrong.worldrulesmanager.rules.RuleSnapshot;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public class WorldRulesScreen extends Screen {

    private static final ResourceLocation HEADER_ICON =
            new ResourceLocation("worldrulesmanager", "textures/gui/rules/doweathercycle.png");

    // Reference logical size; UI scales smoothly to physical window size regardless of Minecraft GUI scale!
    private static final double REF_WIDTH = 1280.0;
    private static final double REF_HEIGHT = 720.0;

    private enum StateFilter {
        ALL("wrm.gui.filter.all"),
        ON("wrm.gui.filter.on"),
        OFF("wrm.gui.filter.off"),
        MODIFIED("wrm.gui.filter.modified");

        final String langKey;
        StateFilter(String langKey) { this.langKey = langKey; }
        StateFilter next() {
            StateFilter[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    private static final class Entry {
        final RuleInfo info;
        String serverValue;
        String draftValue;

        Entry(RuleInfo info, String value) {
            this.info = info;
            this.serverValue = value;
            this.draftValue = value;
        }

        boolean isOn() {
            if (!info.isInt) {
                return Boolean.parseBoolean(draftValue);
            }
            try {
                return Integer.parseInt(draftValue.trim()) > 0;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        boolean isModifiedFromDefault() {
            return !Objects.equals(draftValue, info.defaultValue);
        }

        boolean isPendingSync() {
            return !Objects.equals(draftValue, serverValue);
        }
    }

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Set<ResourceLocation> linearFilteredTextures = new HashSet<>();
    private boolean canEdit;
    private final boolean serverHasMod;

    private Category activeCategory = Category.ALL;
    private StateFilter stateFilter = StateFilter.ALL;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private boolean autoApply = false;

    private String editingIntRuleId = null;
    private String editingIntBuffer = "";

    private double scrollOffset = 0.0;
    private double maxScroll = 0.0;
    private boolean draggingScrollbar = false;
    private double dragScrollGrabOffset = 0.0;

    private String toastMessage = null;
    private long toastUntilMs = 0L;

    // Layout hitboxes rebuilt on render in virtual window-scaled coordinates
    private Rect closeBtnRect;
    private Rect searchBoxRect;
    private Rect clearSearchRect;
    private Rect filterBtnRect;
    private Rect autoApplyBtnRect;
    private Rect revertBtnRect;
    private Rect applyBtnRect;
    private Rect gridViewportRect;
    private Rect scrollbarTrackRect;
    private Rect scrollbarThumbRect;
    private final List<Map.Entry<Preset, Rect>> presetButtons = new ArrayList<>();
    private final List<Map.Entry<Category, Rect>> categoryButtons = new ArrayList<>();

    private static final class CardHit {
        final Entry entry;
        final Rect cardRect;
        final Rect iconRect;
        final Rect resetRect;
        final Rect minusRect;
        final Rect valBoxRect;
        final Rect plusRect;

        CardHit(Entry entry, Rect cardRect, Rect iconRect, Rect resetRect,
                Rect minusRect, Rect valBoxRect, Rect plusRect) {
            this.entry = entry;
            this.cardRect = cardRect;
            this.iconRect = iconRect;
            this.resetRect = resetRect;
            this.minusRect = minusRect;
            this.valBoxRect = valBoxRect;
            this.plusRect = plusRect;
        }
    }

    private final List<CardHit> visibleCardHits = new ArrayList<>();

    public WorldRulesScreen(List<RuleSnapshot> initialRules, boolean canEdit, boolean serverHasMod) {
        super(Component.literal("World Rules Manager"));
        this.canEdit = canEdit;
        this.serverHasMod = serverHasMod;
        loadSnapshots(initialRules, true);
    }

    private static String tr(String key, Object... args) {
        return I18n.get(key, args);
    }

    private static String getRuleTitle(RuleInfo info) {
        if (I18n.exists(info.titleKey)) {
            return I18n.get(info.titleKey);
        }
        String vanillaKey = "gamerule." + info.id;
        if (I18n.exists(vanillaKey)) {
            return I18n.get(vanillaKey);
        }
        return info.id;
    }

    private static String getRuleDesc(RuleInfo info) {
        if (I18n.exists(info.descKey)) {
            return I18n.get(info.descKey);
        }
        String vanillaDescKey = "gamerule." + info.id + ".description";
        if (I18n.exists(vanillaDescKey)) {
            return I18n.get(vanillaDescKey);
        }
        String modName = ModIconResolver.getOwningModName(info.id);
        if (modName != null) {
            return I18n.get("wrm.gui.modded_desc_named", modName, info.id);
        }
        return I18n.get("wrm.gui.modded_desc", info.id);
    }

    public void onServerSync(List<RuleSnapshot> snapshots, boolean canEdit, int appliedCount) {
        this.canEdit = canEdit;
        loadSnapshots(snapshots, false);
        if (appliedCount > 0) {
            showToast(tr("wrm.gui.toast.applied", appliedCount));
        }
    }

    private void loadSnapshots(List<RuleSnapshot> snapshots, boolean resetDrafts) {
        Set<String> seen = new HashSet<>();
        for (RuleSnapshot snap : snapshots) {
            seen.add(snap.id());
            Entry existing = entries.get(snap.id());
            if (existing == null) {
                RuleInfo info = RuleMetadata.resolve(snap.id(), snap.isInt(), snap.defaultValue());
                entries.put(snap.id(), new Entry(info, snap.value()));
            } else {
                boolean wasClean = !existing.isPendingSync();
                existing.serverValue = snap.value();
                if (resetDrafts || wasClean) {
                    existing.draftValue = snap.value();
                }
            }
        }
        for (RuleInfo info : RuleMetadata.vanillaRules().values()) {
            if (!seen.contains(info.id) && !entries.containsKey(info.id)) {
                entries.put(info.id, new Entry(info, info.defaultValue));
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- Window-Only Scaling Math (ignores Minecraft's GUI Scale 1/2/3/4/Auto!) ----
    private double computeUiScale() {
        Window win = Minecraft.getInstance().getWindow();
        int fbW = Math.max(1, win.getWidth());
        int fbH = Math.max(1, win.getHeight());
        return Math.max(0.35, Math.min(fbW / REF_WIDTH, fbH / REF_HEIGHT));
    }

    private double toVirtualX(double guiMouseX) {
        Window win = Minecraft.getInstance().getWindow();
        return guiMouseX * win.getGuiScale() / computeUiScale();
    }

    private double toVirtualY(double guiMouseY) {
        Window win = Minecraft.getInstance().getWindow();
        return guiMouseY * win.getGuiScale() / computeUiScale();
    }

    private void bindSmoothIcon(ResourceLocation loc) {
        if (linearFilteredTextures.add(loc)) {
            AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(loc);
            tex.setFilter(true, false);
        }
    }

    private List<Entry> getFilteredEntries() {
        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries.values()) {
            if (activeCategory != Category.ALL && e.info.category != activeCategory) {
                continue;
            }
            boolean on = e.isOn();
            if (stateFilter == StateFilter.ON && !on) continue;
            if (stateFilter == StateFilter.OFF && on) continue;
            if (stateFilter == StateFilter.MODIFIED && !e.isModifiedFromDefault() && !e.isPendingSync()) continue;
            if (!q.isEmpty()) {
                String hay = (e.info.id + " " + getRuleTitle(e.info) + " " + getRuleDesc(e.info)).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            out.add(e);
        }
        return out;
    }

    private List<Entry> getPendingEntries() {
        List<Entry> list = new ArrayList<>();
        for (Entry e : entries.values()) {
            if (e.isPendingSync()) {
                list.add(e);
            }
        }
        return list;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xB00B0F16);

        Window win = Minecraft.getInstance().getWindow();
        int fbW = Math.max(1, win.getWidth());
        int fbH = Math.max(1, win.getHeight());
        double mcScale = win.getGuiScale();
        double uiScale = computeUiScale();

        int vw = (int) Math.round(fbW / uiScale);
        int vh = (int) Math.round(fbH / uiScale);
        double vx = mouseX * mcScale / uiScale;
        double vy = mouseY * mcScale / uiScale;

        float poseFactor = (float) (uiScale / mcScale);

        g.pose().pushPose();
        g.pose().scale(poseFactor, poseFactor, 1.0f);

        renderVirtualUi(g, vw, vh, vx, vy, uiScale, fbH);

        g.pose().popPose();
    }

    private void renderVirtualUi(GuiGraphics g, int vw, int vh, double mx, double my, double uiScale, int fbH) {
        Font font = this.font;
        int marginX = Math.max(24, (vw - Math.min(vw - 48, 1520)) / 2);
        int marginY = 20;
        int winX = marginX;
        int winY = marginY;
        int winW = vw - marginX * 2;
        int winH = vh - marginY * 2;

        drawRoundedPanel(g, winX, winY, winW, winH, 0xFF1A222C, 0xFF4A6078, 2);

        // ---- 1. TOP HEADER BAR (No version text!) ----
        int hdrX = winX + 14;
        int hdrY = winY + 12;
        int hdrW = winW - 28;
        int hdrH = 56;
        drawRoundedPanel(g, hdrX, hdrY, hdrW, hdrH, 0xFF222C3A, 0xFF3E5066, 1);

        bindSmoothIcon(HEADER_ICON);
        g.blit(HEADER_ICON, hdrX + 10, hdrY + 7, 42, 42, 0f, 0f, 256, 256, 256, 256);

        g.pose().pushPose();
        g.pose().translate(hdrX + 60, hdrY + 10, 0);
        g.pose().scale(1.45f, 1.45f, 1.0f);
        g.drawString(font, "WORLD RULES MANAGER", 0, 0, 0xFFF2F8FF, true);
        g.pose().popPose();

        // Preset buttons under title
        presetButtons.clear();
        int px = hdrX + 60;
        int py = hdrY + 31;
        String presetsLabel = tr("wrm.gui.presets");
        g.drawString(font, presetsLabel, px, py + 5, 0xFF94AEC8, false);
        px += font.width(presetsLabel) + 6;
        for (Preset preset : RuleMetadata.PRESETS) {
            String pLabel = tr(preset.langKey);
            int bw = font.width(pLabel) + 14;
            Rect r = new Rect(px, py, bw, 18);
            boolean hov = canEdit && r.contains(mx, my);
            drawRoundedPanel(g, r.x, r.y, r.w, r.h, hov ? 0xFF2C3E52 : 0xFF1A232E, hov ? 0xFF38BDF8 : 0xFF445870, 1);
            g.drawString(font, pLabel, r.x + 7, r.y + 5, canEdit ? 0xFFE6EEF8 : 0xFF6E7F92, false);
            presetButtons.add(Map.entry(preset, r));
            px += bw + 5;
        }

        // Close [X] button & Search Box on right side of Header
        closeBtnRect = new Rect(hdrX + hdrW - 38, hdrY + 13, 28, 30);
        boolean closeHov = closeBtnRect.contains(mx, my);
        drawRoundedPanel(g, closeBtnRect.x, closeBtnRect.y, closeBtnRect.w, closeBtnRect.h,
                closeHov ? 0xFF7F1D1D : 0xFF3A2329, closeHov ? 0xFFF87171 : 0xFFB84A52, 1);
        drawCentered(g, font, "X", closeBtnRect.x + closeBtnRect.w / 2, closeBtnRect.y + 11, 0xFFFFD6D6);

        int searchW = Math.min(250, Math.max(150, hdrX + hdrW - 50 - px - 12));
        searchBoxRect = new Rect(closeBtnRect.x - 10 - searchW, hdrY + 13, searchW, 30);
        boolean searchHov = searchBoxRect.contains(mx, my);
        drawRoundedPanel(g, searchBoxRect.x, searchBoxRect.y, searchBoxRect.w, searchBoxRect.h,
                0xFF141A22, searchFocused ? 0xFF38BDF8 : (searchHov ? 0xFF607D9C : 0xFF445870), 1);

        if (searchQuery.isEmpty() && !searchFocused) {
            g.drawString(font, tr("wrm.gui.search_placeholder"), searchBoxRect.x + 10, searchBoxRect.y + 11, 0xFF7E92A8, false);
            clearSearchRect = null;
        } else {
            String cursor = (searchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) ? "|" : "";
            String shown = font.plainSubstrByWidth(searchQuery, searchBoxRect.w - 30) + cursor;
            g.drawString(font, shown, searchBoxRect.x + 10, searchBoxRect.y + 11, 0xFFF0F6FF, false);
            if (!searchQuery.isEmpty()) {
                clearSearchRect = new Rect(searchBoxRect.x + searchBoxRect.w - 22, searchBoxRect.y + 6, 16, 18);
                drawCentered(g, font, "x", clearSearchRect.x + 8, clearSearchRect.y + 5,
                        clearSearchRect.contains(mx, my) ? 0xFFF87171 : 0xFF94A3B8);
            } else {
                clearSearchRect = null;
            }
        }

        // ---- 2. CATEGORY TABS + STATE FILTER STRIP ----
        int tabY = hdrY + hdrH + 10;
        int tx = hdrX;
        categoryButtons.clear();

        for (Category cat : Category.values()) {
            int total = 0;
            int mod = 0;
            for (Entry e : entries.values()) {
                if (cat == Category.ALL || e.info.category == cat) {
                    total++;
                    if (e.isModifiedFromDefault()) mod++;
                }
            }
            String txt = tr(cat.langKey) + " (" + total + ")" + (mod > 0 ? " *" + mod : "");
            int tw = font.width(txt) + 24;
            Rect r = new Rect(tx, tabY, tw, 26);
            boolean active = activeCategory == cat;
            boolean hov = r.contains(mx, my);
            drawRoundedPanel(g, r.x, r.y, r.w, r.h,
                    active ? 0xFF2A3A4E : (hov ? 0xFF233040 : 0xFF1D2633),
                    active ? cat.color : (hov ? 0xFF566E88 : 0xFF3A495C), active ? 2 : 1);
            g.fill(r.x + 7, r.y + 10, r.x + 13, r.y + 16, cat.color);
            g.drawString(font, txt, r.x + 17, r.y + 9, active ? 0xFFF4F8FF : 0xFFB0C0D4, false);
            categoryButtons.add(Map.entry(cat, r));
            tx += tw + 6;
        }

        String filterLabel = tr(stateFilter.langKey);
        int fw = font.width(filterLabel) + 18;
        filterBtnRect = new Rect(hdrX + hdrW - fw, tabY, fw, 26);
        boolean fHov = filterBtnRect.contains(mx, my);
        drawRoundedPanel(g, filterBtnRect.x, filterBtnRect.y, filterBtnRect.w, filterBtnRect.h,
                stateFilter != StateFilter.ALL ? 0xFF26384C : 0xFF1D2633,
                stateFilter != StateFilter.ALL || fHov ? 0xFF38BDF8 : 0xFF3A495C, 1);
        drawCentered(g, font, filterLabel, filterBtnRect.x + filterBtnRect.w / 2, filterBtnRect.y + 9, 0xFFDCE8F8);

        // ---- 3. FOOTER BAR ----
        int ftrH = 46;
        int ftrY = winY + winH - ftrH - 12;
        drawRoundedPanel(g, hdrX, ftrY, hdrW, ftrH, 0xFF222C3A, 0xFF3E5066, 1);

        List<Entry> pending = getPendingEntries();
        int btnRight = hdrX + hdrW - 10;

        String applyTxt = tr("wrm.gui.apply");
        int applyW = font.width(applyTxt) + 24;
        applyBtnRect = new Rect(btnRight - applyW, ftrY + 8, applyW, 30);
        boolean canClickApply = canEdit && !pending.isEmpty();
        boolean applyHov = canClickApply && applyBtnRect.contains(mx, my);
        drawRoundedPanel(g, applyBtnRect.x, applyBtnRect.y, applyBtnRect.w, applyBtnRect.h,
                canClickApply ? (applyHov ? 0xFF16A34A : 0xFF22C55E) : 0xFF26332D,
                canClickApply ? 0xFF86EFAC : 0xFF3E5248, 1);
        drawCentered(g, font, applyTxt, applyBtnRect.x + applyBtnRect.w / 2, applyBtnRect.y + 11,
                canClickApply ? 0xFF052E16 : 0xFF6E8578);
        btnRight = applyBtnRect.x - 8;

        String revTxt = tr("wrm.gui.revert");
        int revW = font.width(revTxt) + 18;
        revertBtnRect = new Rect(btnRight - revW, ftrY + 8, revW, 30);
        boolean revEnabled = !pending.isEmpty();
        boolean revHov = revEnabled && revertBtnRect.contains(mx, my);
        drawRoundedPanel(g, revertBtnRect.x, revertBtnRect.y, revertBtnRect.w, revertBtnRect.h,
                revHov ? 0xFF2A3646 : 0xFF1B2430, revEnabled ? 0xFF5A728E : 0xFF334152, 1);
        drawCentered(g, font, revTxt, revertBtnRect.x + revertBtnRect.w / 2, revertBtnRect.y + 11,
                revEnabled ? 0xFFDCE6F2 : 0xFF64748B);
        btnRight = revertBtnRect.x - 8;

        String autoTxt = tr(autoApply ? "wrm.gui.auto_apply.on" : "wrm.gui.auto_apply.off");
        int autoW = font.width(autoTxt) + 18;
        autoApplyBtnRect = new Rect(btnRight - autoW, ftrY + 8, autoW, 30);
        boolean autoHov = autoApplyBtnRect.contains(mx, my);
        drawRoundedPanel(g, autoApplyBtnRect.x, autoApplyBtnRect.y, autoApplyBtnRect.w, autoApplyBtnRect.h,
                autoApply ? 0xFF1E3A2F : (autoHov ? 0xFF263242 : 0xFF1B2430),
                autoApply ? 0xFF22C55E : 0xFF475B73, 1);
        drawCentered(g, font, autoTxt, autoApplyBtnRect.x + autoApplyBtnRect.w / 2, autoApplyBtnRect.y + 11,
                autoApply ? 0xFF86EFAC : 0xFFB8C7D8);
        btnRight = autoApplyBtnRect.x - 12;

        String statusLine;
        int statusCol;
        if (!canEdit) {
            statusLine = tr("wrm.gui.status.readonly");
            statusCol = 0xFFFBBF24;
        } else if (pending.isEmpty()) {
            statusLine = tr("wrm.gui.status.ready");
            statusCol = 0xFF9EB4CC;
        } else {
            StringBuilder sb = new StringBuilder(tr("wrm.gui.status.pending", pending.size()));
            for (int i = 0; i < pending.size(); i++) {
                if (i > 0) sb.append("  |  ");
                Entry pe = pending.get(i);
                sb.append("/gamerule ").append(pe.info.id).append(' ').append(pe.draftValue);
            }
            statusLine = sb.toString();
            statusCol = 0xFF7DD3FC;
        }
        int availStatusW = Math.max(60, btnRight - (hdrX + 14));
        g.drawString(font, font.plainSubstrByWidth(statusLine, availStatusW), hdrX + 12, ftrY + 19, statusCol, false);

        // ---- 4. SCROLLABLE RESPONSIVE CARD GRID ----
        int gridX = hdrX;
        int gridY = tabY + 34;
        int gridW = hdrW - 12;
        int gridH = Math.max(80, ftrY - 10 - gridY);
        gridViewportRect = new Rect(gridX, gridY, gridW, gridH);

        List<Entry> filtered = getFilteredEntries();
        int gap = 10;
        int cols = Math.max(3, Math.min(7, (gridW + gap) / 225));
        int cardW = (gridW - gap * (cols - 1)) / cols;
        int cardH = 92;

        int rows = (filtered.size() + cols - 1) / cols;
        int contentH = Math.max(0, rows * cardH + Math.max(0, rows - 1) * gap);
        maxScroll = Math.max(0.0, contentH - gridH);
        scrollOffset = Mth.clamp(scrollOffset, 0.0, maxScroll);

        visibleCardHits.clear();
        CardHit hoveredCard = null;

        g.flush();
        int scX = Math.max(0, (int) Math.round(gridX * uiScale));
        int scYTop = (int) Math.round(gridY * uiScale);
        int scW = Math.max(0, (int) Math.round(gridW * uiScale));
        int scH = Math.max(0, (int) Math.round(gridH * uiScale));
        int scY = Math.max(0, fbH - (scYTop + scH));
        RenderSystem.enableScissor(scX, scY, scW, scH);

        if (filtered.isEmpty()) {
            drawCentered(g, font, tr("wrm.gui.empty"), gridX + gridW / 2, gridY + gridH / 2 - 6, 0xFF94A3B8);
        } else {
            for (int i = 0; i < filtered.size(); i++) {
                Entry e = filtered.get(i);
                int r = i / cols;
                int c = i % cols;
                int cx = gridX + c * (cardW + gap);
                int cy = (int) Math.round(gridY + r * (cardH + gap) - scrollOffset);

                if (cy + cardH < gridY || cy > gridY + gridH) {
                    continue;
                }

                Rect cRect = new Rect(cx, cy, cardW, cardH);
                boolean inViewMouse = gridViewportRect.contains(mx, my);
                boolean cardHov = inViewMouse && cRect.contains(mx, my);
                boolean on = e.isOn();

                int borderCol = on
                        ? (cardHov ? 0xFF4ADE80 : 0xFF22C55E)
                        : (cardHov ? 0xFF647B96 : 0xFF3E4C5E);
                int bgCol = on
                        ? (cardHov ? 0xFF263545 : 0xFF212E3C)
                        : (cardHov ? 0xFF202834 : 0xFF1B222C);

                drawRoundedPanel(g, cx, cy, cardW, cardH, bgCol, borderCol, on ? 2 : 1);

                if (e.isPendingSync()) {
                    g.fill(cx + cardW - 18, cy + 3, cx + cardW - 5, cy + 5, 0xFF38BDF8);
                }

                int iconSize = 68;
                int ix = cx + 10;
                int iy = cy + (cardH - iconSize) / 2;
                Rect iRect = new Rect(ix, iy, iconSize, iconSize);

                ResourceLocation iconLoc = ModIconResolver.resolveIcon(e.info);
                bindSmoothIcon(iconLoc);
                if (!on) {
                    g.setColor(0.46f, 0.49f, 0.54f, 0.85f);
                }
                g.blit(iconLoc, ix, iy, iconSize, iconSize, 0f, 0f, 256, 256, 256, 256);
                if (!on) {
                    g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
                }

                int textX = ix + iconSize + 10;
                int textMaxW = cardW - (iconSize + 28);

                Rect rstRect = null;
                if (canEdit && e.isModifiedFromDefault()) {
                    rstRect = new Rect(cx + cardW - 22, cy + 8, 15, 15);
                    boolean rHov = inViewMouse && rstRect.contains(mx, my);
                    drawRoundedPanel(g, rstRect.x, rstRect.y, rstRect.w, rstRect.h,
                            rHov ? 0xFF4A3718 : 0xFF28241C, 0xFFF59E0B, 1);
                    drawCentered(g, font, "R", rstRect.x + 8, rstRect.y + 4, 0xFFFBBF24);
                    textMaxW -= 16;
                }

                String localizedTitle = getRuleTitle(e.info);
                String titleStr = font.plainSubstrByWidth(localizedTitle, Math.max(30, textMaxW));
                g.drawString(font, titleStr, textX, cy + 14, on ? 0xFFF4F8FF : 0xFF9AA8BA, false);

                String idStr = font.plainSubstrByWidth(e.info.id, Math.max(30, cardW - (iconSize + 26)));
                g.drawString(font, idStr, textX, cy + 29, 0xFF7890AA, false);

                Rect minusRect = null;
                Rect valRect = null;
                Rect plusRect = null;

                if (e.info.isInt) {
                    int sy = cy + 54;
                    minusRect = new Rect(textX, sy, 20, 22);
                    int valW = Math.min(68, Math.max(44, cardW - (iconSize + 76)));
                    valRect = new Rect(textX + 23, sy, valW, 22);
                    plusRect = new Rect(valRect.x + valRect.w + 3, sy, 20, 22);

                    boolean mHov = canEdit && inViewMouse && minusRect.contains(mx, my);
                    boolean vHov = canEdit && inViewMouse && valRect.contains(mx, my);
                    boolean pHov = canEdit && inViewMouse && plusRect.contains(mx, my);
                    boolean editingThis = Objects.equals(editingIntRuleId, e.info.id);

                    drawRoundedPanel(g, minusRect.x, minusRect.y, minusRect.w, minusRect.h,
                            mHov ? 0xFF2B3B4E : 0xFF161E28, mHov ? 0xFF38BDF8 : 0xFF475B73, 1);
                    drawCentered(g, font, "-", minusRect.x + 10, minusRect.y + 7, 0xFFE8F0FA);

                    drawRoundedPanel(g, valRect.x, valRect.y, valRect.w, valRect.h,
                            0xFF121820, editingThis ? 0xFF22C55E : (vHov ? 0xFF38BDF8 : 0xFF3898C8), 1);
                    String dispVal = editingThis
                            ? (editingIntBuffer + ((System.currentTimeMillis() / 450L) % 2L == 0L ? "|" : ""))
                            : e.draftValue;
                    drawCentered(g, font, font.plainSubstrByWidth(dispVal, valRect.w - 6),
                            valRect.x + valRect.w / 2, valRect.y + 7, 0xFF7DD3FC);

                    drawRoundedPanel(g, plusRect.x, plusRect.y, plusRect.w, plusRect.h,
                            pHov ? 0xFF2B3B4E : 0xFF161E28, pHov ? 0xFF38BDF8 : 0xFF475B73, 1);
                    drawCentered(g, font, "+", plusRect.x + 10, plusRect.y + 7, 0xFFE8F0FA);
                }

                CardHit hit = new CardHit(e, cRect, iRect, rstRect, minusRect, valRect, plusRect);
                visibleCardHits.add(hit);
                if (cardHov) {
                    hoveredCard = hit;
                }
            }
        }

        g.flush();
        RenderSystem.disableScissor();

        // ---- 5. SCROLLBAR ----
        int sbX = gridX + gridW + 4;
        scrollbarTrackRect = new Rect(sbX, gridY, 7, gridH);
        g.fill(scrollbarTrackRect.x, scrollbarTrackRect.y,
                scrollbarTrackRect.x + scrollbarTrackRect.w, scrollbarTrackRect.y + scrollbarTrackRect.h, 0xFF141B24);
        if (maxScroll > 0) {
            int thumbH = Math.max(28, (int) Math.round((double) gridH * gridH / (gridH + maxScroll)));
            int thumbY = gridY + (int) Math.round((scrollOffset / maxScroll) * (gridH - thumbH));
            scrollbarThumbRect = new Rect(sbX, thumbY, 7, thumbH);
            boolean sbHov = draggingScrollbar || scrollbarThumbRect.contains(mx, my);
            g.fill(scrollbarThumbRect.x, scrollbarThumbRect.y,
                    scrollbarThumbRect.x + scrollbarThumbRect.w, scrollbarThumbRect.y + scrollbarThumbRect.h,
                    sbHov ? 0xFF38BDF8 : 0xFF526A84);
        } else {
            scrollbarThumbRect = null;
        }

        // ---- 6. TOAST NOTIFICATION ----
        if (toastMessage != null && System.currentTimeMillis() < toastUntilMs) {
            int tw = font.width(toastMessage) + 26;
            int txBox = winX + (winW - tw) / 2;
            int tyBox = winY + 6;
            drawRoundedPanel(g, txBox, tyBox, tw, 24, 0xFF14532D, 0xFF4ADE80, 1);
            drawCentered(g, font, toastMessage, txBox + tw / 2, tyBox + 8, 0xFFECFDF5);
        }

        // ---- 7. HOVER TOOLTIP ----
        if (hoveredCard != null) {
            renderRuleTooltip(g, font, hoveredCard.entry, (int) mx, (int) my, vw, vh);
        }
    }

    private void renderRuleTooltip(GuiGraphics g, Font font, Entry e, int mx, int my, int vw, int vh) {
        int maxW = 264;
        List<FormattedCharSequence> descLines = font.split(Component.literal(getRuleDesc(e.info)), maxW - 18);
        int boxH = 54 + descLines.size() * 11;
        int bx = mx + 14;
        int by = my + 12;
        if (bx + maxW > vw - 10) bx = mx - maxW - 10;
        if (by + boxH > vh - 10) by = vh - boxH - 10;
        bx = Math.max(10, bx);
        by = Math.max(10, by);

        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        drawRoundedPanel(g, bx, by, maxW, boxH, 0xF4131922, e.isOn() ? 0xFF22C55E : 0xFF4E637A, 1);
        g.drawString(font, getRuleTitle(e.info), bx + 9, by + 8, 0xFFF8FAFC, false);
        g.drawString(font, "/gamerule " + e.info.id + " " + e.draftValue, bx + 9, by + 21, 0xFF38BDF8, false);

        int ly = by + 35;
        for (FormattedCharSequence line : descLines) {
            g.drawString(font, line, bx + 9, ly, 0xFFCBD5E1, false);
            ly += 11;
        }

        String defNote = tr(e.info.isInt ? "wrm.gui.tooltip.default_int" : "wrm.gui.tooltip.default_bool", e.info.defaultValue);
        g.drawString(font, font.plainSubstrByWidth(defNote, maxW - 16), bx + 9, ly + 3, 0xFF94A3B8, false);
        g.pose().popPose();
    }

    private static void drawRoundedPanel(GuiGraphics g, int x, int y, int w, int h, int fill, int border, int bw) {
        if (w <= 4 || h <= 4) return;
        g.fill(x + 1, y, x + w - 1, y + h, border);
        g.fill(x, y + 1, x + w, y + h - 1, border);
        g.fill(x + bw, y + bw, x + w - bw, y + h - bw, fill);
    }

    private static void drawCentered(GuiGraphics g, Font font, String text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color, false);
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void showToast(String msg) {
        this.toastMessage = msg;
        this.toastUntilMs = System.currentTimeMillis() + 2500L;
    }

    private void commitIfAutoApply() {
        if (autoApply && canEdit) {
            applyPendingToServer();
        }
    }

    public void applyPendingToServer() {
        if (!canEdit) return;
        commitActiveIntEdit();
        List<Entry> pending = getPendingEntries();
        if (pending.isEmpty()) return;

        if (serverHasMod) {
            Map<String, String> payload = new LinkedHashMap<>();
            for (Entry e : pending) {
                payload.put(e.info.id, e.draftValue);
            }
            WrmNetwork.CHANNEL.sendToServer(new WrmNetwork.C2SApplyRulesPacket(payload));
        } else if (Minecraft.getInstance().player != null) {
            for (Entry e : pending) {
                Minecraft.getInstance().player.connection.sendUnsignedCommand("gamerule " + e.info.id + " " + e.draftValue);
                e.serverValue = e.draftValue;
            }
            showToast(tr("wrm.gui.toast.commands_sent", pending.size()));
        }
    }

    private void commitActiveIntEdit() {
        if (editingIntRuleId == null) return;
        Entry e = entries.get(editingIntRuleId);
        if (e != null && !editingIntBuffer.isBlank()) {
            try {
                int v = Integer.parseInt(editingIntBuffer.trim());
                v = Mth.clamp(v, e.info.min, e.info.max);
                e.draftValue = Integer.toString(v);
            } catch (NumberFormatException ignored) {
            }
        }
        editingIntRuleId = null;
        editingIntBuffer = "";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double vx = toVirtualX(mouseX);
        double vy = toVirtualY(mouseY);

        boolean clickedSearch = searchBoxRect != null && searchBoxRect.contains(vx, vy);
        searchFocused = clickedSearch;
        if (clickedSearch && button == 1) {
            searchQuery = "";
            scrollOffset = 0;
            return true;
        }
        if (clearSearchRect != null && clearSearchRect.contains(vx, vy)) {
            searchQuery = "";
            scrollOffset = 0;
            playClick();
            return true;
        }

        if (closeBtnRect != null && closeBtnRect.contains(vx, vy)) {
            playClick();
            onClose();
            return true;
        }

        for (Map.Entry<Category, Rect> cb : categoryButtons) {
            if (cb.getValue().contains(vx, vy)) {
                commitActiveIntEdit();
                activeCategory = cb.getKey();
                scrollOffset = 0;
                playClick();
                return true;
            }
        }

        if (filterBtnRect != null && filterBtnRect.contains(vx, vy)) {
            commitActiveIntEdit();
            stateFilter = stateFilter.next();
            scrollOffset = 0;
            playClick();
            return true;
        }

        if (canEdit) {
            for (Map.Entry<Preset, Rect> pb : presetButtons) {
                if (pb.getValue().contains(vx, vy)) {
                    commitActiveIntEdit();
                    Preset preset = pb.getKey();
                    for (Entry e : entries.values()) {
                        e.draftValue = e.info.defaultValue;
                    }
                    for (Map.Entry<String, String> ov : preset.overrides.entrySet()) {
                        Entry target = entries.get(ov.getKey());
                        if (target != null) {
                            target.draftValue = ov.getValue();
                        }
                    }
                    playClick();
                    showToast(tr("wrm.gui.toast.preset", tr(preset.langKey)));
                    commitIfAutoApply();
                    return true;
                }
            }
        }

        if (autoApplyBtnRect != null && autoApplyBtnRect.contains(vx, vy)) {
            autoApply = !autoApply;
            playClick();
            if (autoApply) {
                commitIfAutoApply();
            }
            return true;
        }

        if (revertBtnRect != null && revertBtnRect.contains(vx, vy) && !getPendingEntries().isEmpty()) {
            commitActiveIntEdit();
            for (Entry e : entries.values()) {
                e.draftValue = e.serverValue;
            }
            playClick();
            showToast(tr("wrm.gui.toast.reverted"));
            return true;
        }

        if (applyBtnRect != null && applyBtnRect.contains(vx, vy) && canEdit && !getPendingEntries().isEmpty()) {
            playClick();
            applyPendingToServer();
            return true;
        }

        if (scrollbarThumbRect != null && scrollbarThumbRect.contains(vx, vy)) {
            draggingScrollbar = true;
            dragScrollGrabOffset = vy - scrollbarThumbRect.y;
            return true;
        }
        if (scrollbarTrackRect != null && scrollbarTrackRect.contains(vx, vy) && maxScroll > 0 && scrollbarThumbRect != null) {
            double ratio = Mth.clamp((vy - scrollbarTrackRect.y - scrollbarThumbRect.h / 2.0)
                    / (double) Math.max(1, scrollbarTrackRect.h - scrollbarThumbRect.h), 0.0, 1.0);
            scrollOffset = ratio * maxScroll;
            return true;
        }

        if (canEdit && gridViewportRect != null && gridViewportRect.contains(vx, vy)) {
            for (CardHit hit : visibleCardHits) {
                if (!hit.cardRect.contains(vx, vy)) continue;
                Entry e = hit.entry;

                if (hit.resetRect != null && hit.resetRect.contains(vx, vy)) {
                    commitActiveIntEdit();
                    e.draftValue = e.info.defaultValue;
                    playClick();
                    commitIfAutoApply();
                    return true;
                }

                if (e.info.isInt) {
                    int mult = Screen.hasControlDown() ? 10 : (Screen.hasShiftDown() ? 5 : 1);
                    int delta = Screen.hasAltDown() ? 1 : e.info.step * mult;

                    if (hit.valBoxRect != null && hit.valBoxRect.contains(vx, vy)) {
                        commitActiveIntEdit();
                        editingIntRuleId = e.info.id;
                        editingIntBuffer = e.draftValue;
                        playClick();
                        return true;
                    }
                    commitActiveIntEdit();
                    if (hit.minusRect != null && hit.minusRect.contains(vx, vy)) {
                        stepInt(e, -delta);
                        playClick();
                        commitIfAutoApply();
                        return true;
                    }
                    if (hit.plusRect != null && hit.plusRect.contains(vx, vy)) {
                        stepInt(e, delta);
                        playClick();
                        commitIfAutoApply();
                        return true;
                    }
                    if (hit.iconRect.contains(vx, vy)) {
                        int cur = parseSafe(e.draftValue, 0);
                        int defInt = parseSafe(e.info.defaultValue, 1);
                        e.draftValue = Integer.toString(cur > 0 ? 0 : (defInt > 0 ? defInt : 1));
                        playClick();
                        commitIfAutoApply();
                        return true;
                    }
                } else {
                    commitActiveIntEdit();
                    boolean next = !Boolean.parseBoolean(e.draftValue);
                    e.draftValue = Boolean.toString(next);
                    playClick();
                    commitIfAutoApply();
                    return true;
                }
            }
        }

        commitActiveIntEdit();
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static int parseSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static void stepInt(Entry e, int delta) {
        int cur = parseSafe(e.draftValue, parseSafe(e.info.defaultValue, 0));
        int next = Mth.clamp(cur + delta, e.info.min, e.info.max);
        e.draftValue = Integer.toString(next);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar && scrollbarTrackRect != null && scrollbarThumbRect != null && maxScroll > 0) {
            double vy = toVirtualY(mouseY);
            double avail = Math.max(1, scrollbarTrackRect.h - scrollbarThumbRect.h);
            double ratio = Mth.clamp((vy - dragScrollGrabOffset - scrollbarTrackRect.y) / avail, 0.0, 1.0);
            scrollOffset = ratio * maxScroll;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0) {
            scrollOffset = Mth.clamp(scrollOffset - delta * 34.0, 0.0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (searchFocused && SharedConstants.isAllowedChatCharacter(codePoint)) {
            if (searchQuery.length() < 48) {
                searchQuery += codePoint;
                scrollOffset = 0;
            }
            return true;
        }
        if (editingIntRuleId != null && Character.isDigit(codePoint)) {
            if (editingIntBuffer.length() < 9) {
                editingIntBuffer += codePoint;
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!searchQuery.isEmpty()) {
                    searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                    scrollOffset = 0;
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
            return true;
        }

        if (editingIntRuleId != null) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!editingIntBuffer.isEmpty()) {
                    editingIntBuffer = editingIntBuffer.substring(0, editingIntBuffer.length() - 1);
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                commitActiveIntEdit();
                commitIfAutoApply();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                editingIntRuleId = null;
                editingIntBuffer = "";
                return true;
            }
            return true;
        }

        if (ClientModEvents.OPEN_GUI_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void setDraftForTest(String ruleId, String val) {
        Entry e = entries.get(ruleId);
        if (e != null) {
            e.draftValue = val;
        }
    }
}
