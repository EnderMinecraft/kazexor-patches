/*
 * KazeXor Patches — Copyright (C) 2026 k4z3x0r (https://github.com/k4z3x0r/kazexor-patches)
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Subject to GPL-3.0 Section 7(b) & 7(c) additional terms in NOTICE:
 * Any redistribution, fork, or derivative work MUST preserve this notice
 * and visibly credit https://github.com/k4z3x0r/kazexor-patches.
 */
package app.zaxor.extension.zalo.chat;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.shared.SimpleJson;
import app.zaxor.extension.zalo.ui.ZaloUi;

/**
 * Categorized Aurora X0R Unicode emoji reaction studio with category filter pills, per-device
 * JSON-backed Favorites &amp; Recents bars, full Unicode Emoji block generator, live search filter,
 * optional short-text mode, and validated free-form Unicode emoji input (supporting skin tones,
 * ZWJ sequences, regional flags, and keycap emojis).
 */
public final class EmojiReactionDialog {
    private static final int MAX_RECENTS = 18;
    private static final int MAX_FAVORITES = 24;
    private static final int MAX_EMOJI_UTF16 = 16;

    public interface Callback {
        void onEmojiPicked(String emoji);
    }

    private static final class Category {
        final String labelVi;
        final String labelEn;
        final String[] emojis;

        Category(String labelVi, String labelEn, String[] emojis) {
            this.labelVi = labelVi;
            this.labelEn = labelEn;
            this.emojis = emojis;
        }
    }

    private static final int[][] UNICODE_BLOCKS = {
        { 0x1F600, 0x1F64F }, // Emoticons
        { 0x1F300, 0x1F5FF }, // Misc Symbols & Pictographs
        { 0x1F680, 0x1F6FF }, // Transport & Map
        { 0x1F7E0, 0x1F7EB }, // Geometric Shapes Extended
        { 0x1F900, 0x1F9FF }, // Supplemental Symbols & Pictographs
        { 0x1FA70, 0x1FAFF }, // Symbols & Pictographs Extended-A
        { 0x2600, 0x27BF }    // Misc Symbols & Dingbats
    };

    private static final String[] CURATED_ZWJ_EXTRAS = {
        "❤️‍🔥", "🫡", "🫠", "🥹", "🤝", "👨‍💻", "🏳️‍🌈", "🫶"
    };

    private static final Category[] CATEGORIES = {
        new Category("🔥 Phổ biến", "🔥 Popular", new String[] {
            "🔥", "💀", "😭", "🤣", "🥹", "😍", "🤩", "😎", "🥳", "🤯", "🫡", "🫶",
            "❤️", "💔", "💯", "✨", "⚡", "🎉", "🏆", "👑", "💎", "🌹", "🍀", "👀"
        }),
        new Category("😂 Biểu cảm", "😂 Faces", new String[] {
            "😂", "😊", "😇", "😉", "😏", "😒", "🙄", "😬", "😱", "😡", "🤬", "🤡",
            "🥺", "🫠", "🤭", "🤫", "🤔", "😴", "🤢", "🥶", "🥵", "😈", "👻", "👽"
        }),
        new Category("❤️ Tình cảm", "❤️ Hearts", new String[] {
            "❤️", "🩷", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "❤️‍🔥", "❤️‍🩹", "💖",
            "💘", "💝", "💞", "💕", "💋", "🥰", "😘", "🤗", "🫂", "💐", "🌷", "🌸"
        }),
        new Category("👍 Cử chỉ", "👍 Hands", new String[] {
            "👍", "👎", "👏", "🙌", "🤝", "🙏", "💪", "✌️", "👌", "🤌", "🫰", "🤙",
            "👋", "🫶", "👊", "✊", "🤞", "🤟", "🤘", "🫵", "👀", "🧠", "💃", "🕺"
        }),
        new Category("🐾 Đáng yêu", "🐾 Animals", new String[] {
            "🐱", "🐶", "🦊", "🐼", "🐨", "🐻", "🐸", "🐵", "🦄", "🦋", "🐉", "🦖",
            "🐧", "🐥", "🦆", "🦉", "🐝", "🐙", "🦈", "🐳", "🐢", "🐇", "🐹", "🦦"
        }),
        new Category("☕ Ăn & Chill", "☕ Food & Fun", new String[] {
            "☕", "🧋", "🍺", "🥂", "🍷", "🍕", "🍜", "🍣", "🍔", "🍟", "🎂", "🍰",
            "🍓", "🍉", "🍑", "🥑", "🚀", "🚗", "✈️", "🎵", "🎮", "⚽", "🎯", "🇻🇳"
        }),
        new Category("🌐 Tất cả", "🌐 All Unicode", generateAllUnicodeEmojis())
    };

    private EmojiReactionDialog() { }

    static String[] generateAllUnicodeEmojis() {
        Set<String> seen = new LinkedHashSet<>();
        for (String extra : CURATED_ZWJ_EXTRAS) {
            seen.add(extra);
        }
        for (int[] block : UNICODE_BLOCKS) {
            for (int cp = block[0]; cp <= block[1]; cp++) {
                if (!Character.isDefined(cp)) continue;
                int type = Character.getType(cp);
                if (type == Character.OTHER_SYMBOL || type == Character.MODIFIER_SYMBOL) {
                    seen.add(new String(Character.toChars(cp)));
                }
            }
        }
        return seen.toArray(new String[0]);
    }

    /** Pure helper to record a newly used emoji at the front of the bounded JSON recents array. */
    public static String prependRecent(String existingStored, String emoji) {
        String clean = sanitizeSingleEmoji(emoji);
        if (clean.isEmpty()) return existingStored == null ? "" : existingStored;
        List<String> list = parseRecents(existingStored);
        list.remove(clean);
        list.add(0, clean);
        while (list.size() > MAX_RECENTS) list.remove(list.size() - 1);
        return SimpleJson.stringify(list);
    }

    /** Pure helper to toggle an emoji in the bounded JSON favorites array. */
    public static String toggleFavorite(String existingStored, String emoji) {
        String clean = sanitizeCustomInput(emoji, true);
        if (clean.isEmpty()) return existingStored == null ? "" : existingStored;
        List<String> list = parseEmojiList(existingStored, MAX_FAVORITES, true);
        if (list.contains(clean)) {
            list.remove(clean);
        } else {
            list.add(0, clean);
            while (list.size() > MAX_FAVORITES) list.remove(list.size() - 1);
        }
        return SimpleJson.stringify(list);
    }

    /** Parses JSON-array recents (with graceful fallback for legacy comma-separated lists). */
    public static List<String> parseRecents(String stored) {
        return parseEmojiList(stored, MAX_RECENTS, false);
    }

    private static List<String> parseEmojiList(String stored, int limit, boolean allowText) {
        List<String> out = new ArrayList<>();
        if (stored == null) return out;
        String trimmed = stored.trim();
        if (trimmed.isEmpty()) return out;
        if (trimmed.startsWith("[")) {
            try {
                List<Object> arr = SimpleJson.parseArray(trimmed);
                for (Object elem : arr) {
                    if (!(elem instanceof String)) continue;
                    String clean = sanitizeCustomInput((String) elem, allowText);
                    if (!clean.isEmpty() && !out.contains(clean)) {
                        out.add(clean);
                        if (out.size() >= limit) break;
                    }
                }
                return out;
            } catch (SimpleJson.ParseException ignored) {
                return out;
            }
        }
        for (String part : trimmed.split(",")) {
            String clean = sanitizeCustomInput(part, allowText);
            if (!clean.isEmpty() && !out.contains(clean)) {
                out.add(clean);
                if (out.size() >= limit) break;
            }
        }
        return out;
    }

    /**
     * Validates and bounds a single Unicode emoji cluster (<= 16 UTF-16 units), rejecting plain
     * ASCII text, commas, Bidi/format overrides, and dangling ZWJ sequences.
     */
    public static String sanitizeSingleEmoji(String raw) {
        return sanitizeCustomInput(raw, false);
    }

    /**
     * Validates either a strict single Unicode emoji (when {@code allowText == false}) or
     * a short custom reaction string (<= 16 UTF-16 units, stripping control/Bidi chars).
     */
    public static String sanitizeCustomInput(String raw, boolean allowText) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        boolean hasEmojiSymbol = false;
        int i = 0;
        while (i < trimmed.length()) {
            int cp = trimmed.codePointAt(i);
            int charCount = Character.charCount(cp);
            i += charCount;
            if (Character.isISOControl(cp)) break;
            if (!allowText && Character.isWhitespace(cp)) break;
            if (cp == ',' || isDisallowedFormatOrBidi(cp)) return "";
            if (!allowText && ((cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z'))) return "";
            if (sb.length() + charCount > MAX_EMOJI_UTF16) break;
            sb.appendCodePoint(cp);
            int type = Character.getType(cp);
            if (type == Character.OTHER_SYMBOL
                    || type == Character.MODIFIER_SYMBOL
                    || cp == 0x20E3
                    || (cp >= 0x1F1E6 && cp <= 0x1F1FF)) {
                hasEmojiSymbol = true;
            }
        }
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == '\u200D') {
            sb.setLength(sb.length() - 1);
        }
        if (allowText) {
            return sb.toString().trim();
        }
        return hasEmojiSymbol ? sb.toString() : "";
    }

    private static boolean isDisallowedFormatOrBidi(int cp) {
        if (cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E) return false; // ZWJ & variation selectors
        if (cp == 0x061C || cp == 0xFEFF) return true;
        if (cp >= 0x200B && cp <= 0x200F) return true;
        if (cp == 0x2028 || cp == 0x2029) return true;
        if (cp >= 0x202A && cp <= 0x202E) return true;
        if (cp >= 0x2060 && cp <= 0x206F) return true;
        return cp >= 0xE0000 && cp <= 0xE007F;
    }

    private static boolean matchesQuery(String emoji, String query) {
        if (query.isEmpty()) return true;
        if (emoji.toLowerCase(Locale.ROOT).contains(query)) return true;
        for (int i = 0; i < emoji.length(); ) {
            int cp = emoji.codePointAt(i);
            i += Character.charCount(cp);
            String hex = Integer.toHexString(cp).toLowerCase(Locale.ROOT);
            if (hex.contains(query)) return true;
        }
        return false;
    }

    public static void show(Context context, boolean darkMode, boolean vietnamese, Callback callback) {
        if (context == null || callback == null) return;
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = ZaloUi.px(context, 16);
        root.setPadding(pad, ZaloUi.px(context, 14), pad, pad);
        GradientDrawable rootBg = new GradientDrawable();
        rootBg.setCornerRadius(ZaloUi.px(context, 20));
        rootBg.setColor(darkMode ? 0xFF141923 : 0xFFFFFFFF);
        rootBg.setStroke(ZaloUi.px(context, 1), darkMode ? 0xFF28354D : 0xFFDCE6F7);
        root.setBackground(rootBg);

        // Header
        TextView titleView = new TextView(context);
        titleView.setText(vietnamese ? "✨ Thả Emoji Bất Kỳ" : "✨ Pick Any Emoji");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(ZaloUi.primaryText(context, darkMode));
        root.addView(titleView);

        TextView subView = new TextView(context);
        subView.setText(vietnamese
            ? "Chạm để thả, nhấn giữ để ghim Yêu thích hoặc tìm toàn bộ Unicode"
            : "Tap to react, long-press to pin Favorites, or search full Unicode");
        subView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subView.setTextColor(ZaloUi.secondaryText(darkMode));
        subView.setPadding(0, ZaloUi.px(context, 2), 0, ZaloUi.px(context, 10));
        root.addView(subView);

        // Custom input row + Aa text mode toggle
        LinearLayout inputRow = new LinearLayout(context);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setCornerRadius(ZaloUi.px(context, 14));
        inputBg.setColor(darkMode ? 0xFF1D2433 : 0xFFF3F6FC);
        inputBg.setStroke(ZaloUi.px(context, 1), darkMode ? 0xFF303F5C : 0xFFD4E0F5);
        inputRow.setBackground(inputBg);
        inputRow.setPadding(ZaloUi.px(context, 10), ZaloUi.px(context, 4), ZaloUi.px(context, 6), ZaloUi.px(context, 4));

        EditText customInput = new EditText(context);
        customInput.setSingleLine(true);
        customInput.setBackground(null);
        customInput.setFilters(new InputFilter[] { new InputFilter.LengthFilter(MAX_EMOJI_UTF16) });
        customInput.setHint(vietnamese ? "Nhập emoji hoặc tìm (vd: 1f525)..." : "Type emoji or filter...");
        customInput.setTextColor(ZaloUi.primaryText(context, darkMode));
        customInput.setHintTextColor(ZaloUi.secondaryText(darkMode));
        customInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        inputRow.addView(customInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final boolean[] allowTextMode = { false };
        TextView textModeBtn = new TextView(context);
        textModeBtn.setText("Aa");
        textModeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        textModeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        textModeBtn.setPadding(ZaloUi.px(context, 8), ZaloUi.px(context, 6), ZaloUi.px(context, 8), ZaloUi.px(context, 6));
        LinearLayout.LayoutParams tmLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tmLp.rightMargin = ZaloUi.px(context, 6);
        inputRow.addView(textModeBtn, tmLp);

        TextView sendBtn = new TextView(context);
        sendBtn.setText(vietnamese ? "Thả ngay" : "React");
        sendBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sendBtn.setTypeface(Typeface.DEFAULT_BOLD);
        sendBtn.setTextColor(0xFFFFFFFF);
        GradientDrawable sendBg = new GradientDrawable();
        sendBg.setCornerRadius(ZaloUi.px(context, 11));
        sendBg.setColor(ZaloUi.accentColor(darkMode));
        sendBtn.setBackground(sendBg);
        sendBtn.setPadding(ZaloUi.px(context, 14), ZaloUi.px(context, 8), ZaloUi.px(context, 14), ZaloUi.px(context, 8));
        inputRow.addView(sendBtn);
        root.addView(inputRow);

        // Category tab chips
        HorizontalScrollView tabScroll = new HorizontalScrollView(context);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabRow = new LinearLayout(context);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setPadding(0, ZaloUi.px(context, 10), 0, ZaloUi.px(context, 6));
        tabScroll.addView(tabRow);
        root.addView(tabScroll);

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ZaloUi.px(context, 280));
        scrollLp.topMargin = ZaloUi.px(context, 4);
        root.addView(scroll, scrollLp);

        // Close button
        TextView closeBtn = new TextView(context);
        closeBtn.setText(vietnamese ? "Đóng" : "Close");
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        closeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setTextColor(ZaloUi.secondaryText(darkMode));
        closeBtn.setPadding(0, ZaloUi.px(context, 10), 0, ZaloUi.px(context, 2));
        root.addView(closeBtn);

        int dialogTheme = darkMode
            ? android.R.style.Theme_DeviceDefault_Dialog_Alert
            : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
        AlertDialog dialog = new AlertDialog.Builder(context, dialogTheme)
            .setView(root)
            .create();
        closeBtn.setOnClickListener(v -> dialog.dismiss());

        Callback dispatch = chosen -> {
            String clean = sanitizeCustomInput(chosen, allowTextMode[0]);
            if (clean.isEmpty()) {
                Toast.makeText(context,
                    vietnamese ? "Hãy nhập 1 emoji hợp lệ (hoặc bật Aa)" : "Enter a valid emoji (or enable Aa)",
                    Toast.LENGTH_SHORT).show();
                return;
            }
            if (!allowTextMode[0]) {
                String prev = ZaxorPrefs.of(context).getString(ZaxorPrefs.CUSTOM_EMOJI_RECENTS, "");
                ZaxorPrefs.of(context).edit().putString(ZaxorPrefs.CUSTOM_EMOJI_RECENTS, prependRecent(prev, clean)).apply();
            }
            dialog.dismiss();
            callback.onEmojiPicked(clean);
        };

        sendBtn.setOnClickListener(v -> dispatch.onEmojiPicked(
            customInput.getText() == null ? "" : customInput.getText().toString()));

        final List<String> favorites = new ArrayList<>(
            parseEmojiList(ZaxorPrefs.of(context).getString(ZaxorPrefs.CUSTOM_EMOJI_FAVORITES, ""), MAX_FAVORITES, true));
        final List<String> recents = parseRecents(ZaxorPrefs.of(context).getString(ZaxorPrefs.CUSTOM_EMOJI_RECENTS, ""));
        final int[] activeTab = { 0 };
        final List<TextView> tabChips = new ArrayList<>();

        Runnable styleAa = () -> styleTabChip(textModeBtn, context, darkMode, allowTextMode[0]);
        styleAa.run();
        textModeBtn.setOnClickListener(v -> {
            allowTextMode[0] = !allowTextMode[0];
            styleAa.run();
        });

        final Runnable[] renderGridHolder = new Runnable[1];
        Callback onLongPin = emoji -> {
            String prevFav = ZaxorPrefs.of(context).getString(ZaxorPrefs.CUSTOM_EMOJI_FAVORITES, "");
            String updated = toggleFavorite(prevFav, emoji);
            ZaxorPrefs.of(context).edit().putString(ZaxorPrefs.CUSTOM_EMOJI_FAVORITES, updated).apply();
            favorites.clear();
            favorites.addAll(parseEmojiList(updated, MAX_FAVORITES, true));
            Toast.makeText(context,
                favorites.contains(emoji)
                    ? (vietnamese ? "Đã ghim vào Yêu thích: " + emoji : "Pinned to Favorites: " + emoji)
                    : (vietnamese ? "Đã bỏ khỏi Yêu thích: " + emoji : "Removed from Favorites: " + emoji),
                Toast.LENGTH_SHORT).show();
            if (renderGridHolder[0] != null) renderGridHolder[0].run();
        };

        renderGridHolder[0] = () -> {
            content.removeAllViews();
            String query = customInput.getText() == null ? "" : customInput.getText().toString().trim().toLowerCase(Locale.ROOT);

            if (activeTab[0] == 0 && query.isEmpty() && !favorites.isEmpty()) {
                addSection(content, context, darkMode, vietnamese ? "⭐ Yêu thích" : "⭐ Favorites", favorites, dispatch, onLongPin);
            }
            if (activeTab[0] == 0 && query.isEmpty() && !recents.isEmpty()) {
                addSection(content, context, darkMode, vietnamese ? "Gần đây" : "Recent", recents, dispatch, onLongPin);
            }

            Category cat = CATEGORIES[activeTab[0]];
            List<String> filtered = new ArrayList<>();
            for (String em : cat.emojis) {
                if (matchesQuery(em, query)) {
                    filtered.add(em);
                }
            }
            addSection(content, context, darkMode, vietnamese ? cat.labelVi : cat.labelEn, filtered, dispatch, onLongPin);
            scroll.scrollTo(0, 0);
            for (int idx = 0; idx < tabChips.size(); idx++) {
                styleTabChip(tabChips.get(idx), context, darkMode, idx == activeTab[0]);
            }
        };

        customInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (renderGridHolder[0] != null) renderGridHolder[0].run();
            }
        });

        for (int idx = 0; idx < CATEGORIES.length; idx++) {
            final int tabIdx = idx;
            Category cat = CATEGORIES[idx];
            TextView chip = new TextView(context);
            chip.setText(vietnamese ? cat.labelVi : cat.labelEn);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setPadding(ZaloUi.px(context, 12), ZaloUi.px(context, 6), ZaloUi.px(context, 12), ZaloUi.px(context, 6));
            chip.setOnClickListener(v -> {
                activeTab[0] = tabIdx;
                renderGridHolder[0].run();
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (idx > 0) clp.leftMargin = ZaloUi.px(context, 6);
            tabRow.addView(chip, clp);
            tabChips.add(chip);
        }

        renderGridHolder[0].run();
        dialog.show();
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    private static void styleTabChip(TextView chip, Context context, boolean darkMode, boolean active) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(ZaloUi.px(context, 14));
        if (active) {
            bg.setColor(ZaloUi.accentColor(darkMode));
            chip.setTextColor(0xFFFFFFFF);
        } else {
            bg.setColor(darkMode ? 0xFF1F2737 : 0xFFEEF3FA);
            chip.setTextColor(ZaloUi.secondaryText(darkMode));
        }
        chip.setBackground(bg);
    }

    private static void addSection(LinearLayout parent, Context context, boolean darkMode,
            String title, List<String> emojis, Callback onPick, Callback onLongPin) {
        TextView hdr = new TextView(context);
        hdr.setText(title);
        hdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hdr.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.setTextColor(ZaloUi.secondaryText(darkMode));
        hdr.setPadding(ZaloUi.px(context, 4), ZaloUi.px(context, 8), 0, ZaloUi.px(context, 6));
        parent.addView(hdr);

        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(6);
        int cellSize = ZaloUi.px(context, 46);
        for (String emoji : emojis) {
            TextView cell = new TextView(context);
            cell.setText(emoji);
            cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
            cell.setGravity(Gravity.CENTER);
            cell.setOnClickListener(v -> onPick.onEmojiPicked(emoji));
            if (onLongPin != null) {
                cell.setOnLongClickListener(v -> {
                    onLongPin.onEmojiPicked(emoji);
                    return true;
                });
            }
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = cellSize;
            glp.height = cellSize;
            grid.addView(cell, glp);
        }
        parent.addView(grid);
    }
}
