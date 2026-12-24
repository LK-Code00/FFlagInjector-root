package com.fflag.injector;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;


public class MainActivity extends Activity {

    private static final String FLAGS_PATH = "/data/local/tmp/ClientAppSettings.json";
    private static final String BACKUP_PATH = "/data/local/tmp/ClientAppSettings.json.bak";
    private static final String FPS_PROP = "debug.graphics.game_default_frame_rate.disabled";
    private static final String DEFAULT_PKG = "com.roblox.client";
    private static final String PRESET_PREFS = "fflag_injector_presets";
    private static final int REQUEST_IMPORT_JSON = 1001;
    private static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;

    private static final int BG = Color.parseColor("#0B0A10");
    private static final int CARD = Color.parseColor("#15141C");
    private static final int TEXT = Color.parseColor("#F4F2FA");
    private static final int TEXT_SOFT = Color.parseColor("#DCD8EA");
    private static final int MUTED = Color.parseColor("#B3AFC4");
    private static final int MUTED2 = Color.parseColor("#9793AB");
    private static final int ACCENT = Color.parseColor("#A48BFF");
    private static final int ACCENT_SOFT = Color.parseColor("#CDBFFF");
    private static final int ON_ACCENT = Color.parseColor("#1A1033");
    private static final int SUCCESS = Color.parseColor("#7EE2A8");
    private static final int DANGER = Color.parseColor("#FFA8B2");
    private static final int NAV_IDLE = Color.parseColor("#8E8B9F");
    private static final int DOCK_SUB = Color.parseColor("#2B1E52");
    private static final int DOCK_INVALID = Color.parseColor("#3F0A1B");

    private EditText editor;
    private ScrollView mainScroll;
    private ScrollView logScroll;
    private TextView status;
    private View statusDot;
    private TextView logView;
    private TextView flagCountText;
    private TextView editorValidText;
    private TextView dockStatus;
    private TextView deletePresetText;
    private TextView languageButton;
    private Spinner pkgSpinner;
    private Spinner presetSpinner;
    private Spinner customPresetSpinner;
    private CheckBox fpsPropCheck;
    private LinearLayout dock;

    private final List<String> robloxPkgs = new ArrayList<>();
    private ArrayAdapter<String> pkgAdapter;
    private String[] presetNames;
    private String[] presetJsons;
    private ArrayAdapter<String> presetAdapter;
    private ArrayAdapter<String> customPresetAdapter;
    private final List<String> presetOptionNames = new ArrayList<>();
    private final List<String> presetOptionJsons = new ArrayList<>();
    private final List<String> userPresetNames = new ArrayList<>();
    private final LinkedHashMap<String, String> userPresetJsons = new LinkedHashMap<>();
    private String selectedCustomPresetName = null;
    private boolean suppressPresetLoad = false;
    private boolean languagePt = false;

    private final View[] sectionViews = new View[5];
    private final FrameLayout[] navIcons = new FrameLayout[5];
    private final ImageView[] navIconViews = new ImageView[5];
    private final TextView[] navLabels = new TextView[5];
    private int activeTab = 0;

    private boolean settingText = false;
    private boolean rootOk = false;
    private boolean rootChecked = false;
    private int flagCount = 0;
    private boolean jsonValid = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        languagePt = getSharedPreferences("fflag_injector", MODE_PRIVATE)
                .getBoolean("language_pt", false);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        setPresetNames();
        presetJsons = new String[]{
                presetLowOptimization(),
                presetMediumOptimization(),
                presetHighOptimization()
        };
        loadUserPresets();

        buildUi();
        loadPrefs();
        refreshRobloxAndRoot();
    }

    private void setPresetNames() {
        presetNames = new String[]{
                tx("Low optimization", "Otimização baixa"),
                tx("Medium optimization", "Otimização média"),
                tx("High optimization", "Otimização alta")
        };
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String tx(String english, String portuguese) {
        return languagePt ? portuguese : english;
    }

    private void toggleLanguage() {
        savePrefs();
        languagePt = !languagePt;
        getSharedPreferences("fflag_injector", MODE_PRIVATE)
                .edit().putBoolean("language_pt", languagePt).apply();
        setPresetNames();
        hideKeyboard();
        buildUi();
        loadPrefs();
        refreshRobloxAndRoot();
    }

    private TextView textView(String text, float sizeSp, int color,
                              int style, String family) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create(family, style));
        return tv;
    }

    private ImageView iconView(int resId, int tint) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(resId);
        iv.setColorFilter(tint);
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return iv;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.bg_card_dark);
        c.setPadding(dp(20), dp(20), dp(20), dp(20));
        c.setClipToOutline(true);
        return c;
    }

    private void addCard(LinearLayout root, View card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(16);
        root.addView(card, lp);
    }

    private TextView sectionTitle(String text) {
        TextView title = textView(text, 20f, TEXT, Typeface.BOLD, "sans-serif");
        title.setLetterSpacing(-0.01f);
        title.setGravity(Gravity.CENTER);
        title.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        return title;
    }

    private TextView desc(String text) {
        TextView tv = textView(text, 13f, MUTED, Typeface.NORMAL, "sans-serif");
        tv.setLineSpacing(dp(3), 1f);
        tv.setPadding(0, dp(6), 0, 0);
        return tv;
    }

    private TextView fieldLabel(String text) {
        TextView tv = textView(text, 12f, MUTED, Typeface.NORMAL, "sans-serif-medium");
        tv.setLetterSpacing(0.01f);
        tv.setPadding(dp(2), dp(16), 0, dp(8));
        return tv;
    }

    private TextView hint(String text) {
        TextView tv = textView(text, 11.5f, MUTED, Typeface.NORMAL, "sans-serif");
        tv.setLineSpacing(dp(1), 1f);
        return tv;
    }

    private Button pillButton(String text, int bgRes, int textColor,
                              boolean bold, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(textColor);
        b.setTextSize(14.5f);
        b.setTypeface(Typeface.create("sans-serif-medium",
                bold ? Typeface.BOLD : Typeface.NORMAL));
        b.setBackgroundResource(bgRes);
        b.setStateListAnimator(null);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setOnClickListener(l);
        return b;
    }

    private void addButtonRow(LinearLayout parent, int topMarginDp, int heightDp,
                              View... buttons) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < buttons.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(heightDp), 1f);
            if (i > 0) lp.leftMargin = dp(10);
            row.addView(buttons[i], lp);
        }
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(topMarginDp);
        parent.addView(row, rowLp);
    }

    private void addFullButton(LinearLayout parent, View b, int topMarginDp, int heightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp));
        lp.topMargin = dp(topMarginDp);
        parent.addView(b, lp);
    }

    private ArrayAdapter<String> spinnerAdapter(List<String> list) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, list) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convertView, parent);
                v.setTextColor(TEXT);
                v.setTextSize(14f);
                v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                v.setPadding(dp(16), dp(12), dp(48), dp(12));
                v.setSingleLine(true);
                v.setEllipsize(android.text.TextUtils.TruncateAt.END);
                v.setGravity(Gravity.CENTER_VERTICAL);
                return v;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getDropDownView(position, convertView, parent);
                v.setTextColor(TEXT);
                v.setTextSize(14f);
                v.setBackgroundColor(Color.TRANSPARENT);
                v.setPadding(dp(16), dp(14), dp(16), dp(14));
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private FrameLayout spinnerBox(Spinner sp, ArrayAdapter<String> adapter) {
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundResource(R.drawable.bg_input);
        box.setClickable(true);

        sp.setAdapter(adapter);
        sp.setPopupBackgroundResource(R.drawable.bg_menu);
        sp.setBackground(null);
        sp.setPadding(0, 0, 0, 0);
        sp.setDropDownVerticalOffset(dp(4));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        box.addView(sp, slp);

        ImageView arrow = iconView(R.drawable.ic_chevron_down, ACCENT_SOFT);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(dp(48), dp(52));
        alp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        box.addView(arrow, alp);

        box.setOnClickListener(v -> sp.performClick());
        return box;
    }

    private void buildUi() {
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundResource(R.drawable.bg_app_root);

        mainScroll = new ScrollView(this);
        mainScroll.setBackgroundColor(Color.TRANSPARENT);
        mainScroll.setFillViewport(true);
        mainScroll.setVerticalScrollBarEnabled(true);
        mainScroll.setScrollbarFadingEnabled(false);
        mainScroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        mainScroll.setScrollBarSize(dp(5));
        mainScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            mainScroll.setVerticalScrollbarThumbDrawable(
                    getDrawable(R.drawable.scrollbar_thumb));
            mainScroll.setVerticalScrollbarTrackDrawable(
                    getDrawable(R.drawable.scrollbar_track));
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(20));
        mainScroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ===== Header =====
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout brandMark = new FrameLayout(this);
        brandMark.setBackgroundResource(R.drawable.bg_logo);
        ImageView brandIcon = iconView(R.drawable.ic_bolt, ON_ACCENT);
        brandMark.addView(brandIcon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        header.addView(brandMark, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams headingLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        headingLp.leftMargin = dp(12);
        TextView title = textView("FFlag Injector", 21f, TEXT, Typeface.BOLD, "sans-serif");
        title.setLetterSpacing(-0.01f);
        heading.addView(title);
        TextView tagline = textView(tx("FastFlags for Roblox · root edition", "FastFlags para Roblox · edição root"), 12f,
                MUTED, Typeface.NORMAL, "sans-serif");
        tagline.setPadding(0, dp(2), 0, 0);
        tagline.setSingleLine(true);
        tagline.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.addView(tagline);
        header.addView(heading, headingLp);

        languageButton = textView(languagePt ? "PT" : "EN", 12.5f, ACCENT_SOFT,
                Typeface.BOLD, "sans-serif-medium");
        languageButton.setGravity(Gravity.CENTER);
        languageButton.setBackgroundResource(R.drawable.bg_pill_outline);
        languageButton.setPadding(dp(18), 0, dp(18), 0);
        languageButton.setMinWidth(dp(56));
        languageButton.setMinHeight(dp(48));
        languageButton.setContentDescription(tx("Switch language", "Mudar idioma"));
        languageButton.setOnClickListener(v -> toggleLanguage());
        LinearLayout.LayoutParams langLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        langLp.leftMargin = dp(8);
        header.addView(languageButton, langLp);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ===== Status =====
        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.HORIZONTAL);
        statusCard.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.setBackgroundResource(R.drawable.bg_status);
        statusCard.setPadding(dp(16), dp(14), dp(16), dp(14));

        statusDot = new View(this);
        statusDot.setBackgroundResource(R.drawable.bg_dot);
        statusDot.getBackground().mutate().setTint(MUTED2);
        statusDot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotLp.rightMargin = dp(12);
        statusCard.addView(statusDot, dotLp);

        status = textView(tx("Checking root...", "Verificando root..."), 13.5f, TEXT_SOFT,
                Typeface.NORMAL, "sans-serif");
        status.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.addView(status, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(16);
        statusLp.bottomMargin = dp(16);
        root.addView(statusCard, statusLp);

        // ===== Card: Dispositivo Roblox =====
        LinearLayout deviceCard = card();
        deviceCard.addView(sectionTitle(tx("Roblox device", "Dispositivo Roblox")));
        deviceCard.addView(desc(tx("Detect the installed Roblox package and active process.",
                "Detecta o pacote Roblox instalado e o processo ativo.")));
        deviceCard.addView(fieldLabel(tx("Roblox package", "Pacote Roblox")));

        pkgAdapter = spinnerAdapter(robloxPkgs);
        pkgSpinner = new Spinner(this);
        deviceCard.addView(spinnerBox(pkgSpinner, pkgAdapter), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button detectBtn = pillButton(tx("Detect Roblox / check root", "Detectar Roblox / verificar root"),
                R.drawable.bg_pill_outline, TEXT, false, v -> refreshRobloxAndRoot());
        addFullButton(deviceCard, detectBtn, 14, 52);
        addCard(root, deviceCard);

        // ===== Card: Flags =====
        LinearLayout flagsCard = card();

        FrameLayout flagsHeader = new FrameLayout(this);
        TextView flagsTitle = sectionTitle(tx("FFlags Editor Pro", "Editor de FFlags"));
        FrameLayout.LayoutParams flagsTitleLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        flagsHeader.addView(flagsTitle, flagsTitleLp);
        flagCountText = textView("0", 13f, ACCENT_SOFT, Typeface.NORMAL, "sans-serif-medium");
        flagCountText.setBackgroundResource(R.drawable.bg_chip);
        flagCountText.setGravity(Gravity.CENTER);
        flagCountText.setIncludeFontPadding(false);
        flagCountText.setPadding(dp(12), dp(5), dp(12), dp(5));
        FrameLayout.LayoutParams flagCountLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL);
        flagsHeader.addView(flagCountText, flagCountLp);
        flagsCard.addView(flagsHeader);

        flagsCard.addView(desc(tx("Edit the JSON or import a file. Choose one of three optimization levels, or select a saved JSON preset below.",
                "Edite o JSON ou importe um arquivo. Escolha um dos três níveis de otimização ou selecione um preset JSON salvo abaixo.")));

        flagsCard.addView(fieldLabel(tx("Optimization level", "Nível de otimização")));
        buildPresetOptions();
        presetSpinner = new Spinner(this);
        presetAdapter = spinnerAdapter(java.util.Arrays.asList(presetNames));
        View presetBox = spinnerBox(presetSpinner, presetAdapter);
        flagsCard.addView(presetBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout presetLabelRow = new LinearLayout(this);
        presetLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        presetLabelRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView savedPresetLabel = fieldLabel(tx(
                "Imported / saved JSON presets", "Presets JSON importados / salvos"));
        presetLabelRow.addView(savedPresetLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        deletePresetText = textView(tx("Delete preset", "Excluir preset"), 12f,
                DANGER, Typeface.NORMAL, "sans-serif-medium");
        deletePresetText.setPadding(dp(12), dp(16), dp(2), dp(8));
        deletePresetText.setMinHeight(dp(48));
        deletePresetText.setVisibility(View.GONE);
        deletePresetText.setOnClickListener(v -> confirmDeletePreset());
        presetLabelRow.addView(deletePresetText);
        flagsCard.addView(presetLabelRow);

        customPresetSpinner = new Spinner(this);
        customPresetAdapter = spinnerAdapter(presetOptionNames);
        flagsCard.addView(spinnerBox(customPresetSpinner, customPresetAdapter),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addButtonRow(flagsCard, 12, 50,
                pillButton(tx("Import file", "Importar arquivo"), R.drawable.bg_pill_outline, TEXT, false, v -> importJsonFile()),
                pillButton(tx("Save JSON preset", "Salvar preset JSON"), R.drawable.bg_pill_outline, TEXT, false, v -> saveCurrentAsPreset())
        );

        flagsCard.addView(fieldLabel(tx("Flags JSON", "JSON das flags")));

        editor = new EditorScrollEditText(this);
        editor.setTextColor(TEXT);
        editor.setHintTextColor(MUTED2);
        editor.setHint("{\n  ...\n}");
        editor.setBackgroundResource(R.drawable.bg_editor_dark);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(12.5f);
        editor.setLineSpacing(dp(4), 1f);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setHorizontallyScrolling(false);
        editor.setVerticalScrollBarEnabled(true);
        editor.setScrollbarFadingEnabled(false);
        editor.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        editor.setScrollBarSize(dp(5));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            editor.setVerticalScrollbarThumbDrawable(
                    getDrawable(R.drawable.scrollbar_thumb));
            editor.setVerticalScrollbarTrackDrawable(
                    getDrawable(R.drawable.scrollbar_track));
        }
        editor.setOverScrollMode(View.OVER_SCROLL_NEVER);
        editor.setClipToOutline(true);
        editor.setPadding(dp(16), dp(14), dp(24), dp(14));

        flagsCard.addView(editor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(0, dp(9), 0, 0);
        TextView scrollHint = hint(tx("Tap to edit, drag to scroll", "Toque para editar, arraste para rolar"));
        metaRow.addView(scrollHint, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        editorValidText = textView(tx("Valid JSON", "JSON válido"), 11.5f, SUCCESS,
                Typeface.NORMAL, "sans-serif-medium");
        editorValidText.setPadding(dp(8), 0, 0, 0);
        metaRow.addView(editorValidText);
        flagsCard.addView(metaRow);

        addButtonRow(flagsCard, 14, 50,
                pillButton(tx("Copy JSON", "Copiar JSON"), R.drawable.bg_pill_outline, TEXT, false, v -> copyJson()),
                pillButton(tx("Paste JSON", "Colar JSON"), R.drawable.bg_pill_outline, TEXT, false, v -> pasteJson())
        );

        Button applyBtn = pillButton(tx("Apply + close Roblox", "Aplicar + fechar Roblox"),
                R.drawable.bg_pill_primary, ON_ACCENT, true, v -> applyFlags());
        addFullButton(flagsCard, applyBtn, 12, 54);
        addCard(root, flagsCard);

        // ===== Card: Files and FPS =====
        LinearLayout fileCard = card();
        fileCard.addView(sectionTitle(tx("File and FPS", "Arquivo e FPS")));
        fileCard.addView(desc(tx("Manage ClientAppSettings.json and the FPS system property.",
                "Gerencia o ClientAppSettings.json e a propriedade de FPS.")));

        fpsPropCheck = new CheckBox(this);
        fpsPropCheck.setText(tx("Enable FPS property (game_default_frame_rate.disabled)",
                "Ativar propriedade de FPS (game_default_frame_rate.disabled)"));
        fpsPropCheck.setTextColor(TEXT_SOFT);
        fpsPropCheck.setTextSize(13f);
        fpsPropCheck.setLineSpacing(dp(2), 1f);
        fpsPropCheck.setBackgroundResource(R.drawable.bg_check_row);
        fpsPropCheck.setPadding(dp(14), dp(14), dp(14), dp(14));
        fpsPropCheck.setMinHeight(dp(48));
        int[][] tintStates = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        fpsPropCheck.setButtonTintList(new ColorStateList(
                tintStates, new int[]{ACCENT, MUTED2}));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.topMargin = dp(14);
        fileCard.addView(fpsPropCheck, cbLp);

        addButtonRow(fileCard, 12, 50,
                pillButton(tx("Read flags", "Ler flags"), R.drawable.bg_pill_outline, TEXT, false, v -> readFlags()),
                pillButton("Backup", R.drawable.bg_pill_outline, TEXT, false, v -> backupFlags())
        );

        addButtonRow(fileCard, 10, 50,
                pillButton(tx("Restore", "Restaurar"), R.drawable.bg_pill_outline, TEXT, false, v -> restoreFlags()),
                pillButton(tx("Clear", "Limpar"), R.drawable.bg_pill_outline,
                        Color.parseColor("#F0A3AD"), false, v -> confirmClear())
        );
        addCard(root, fileCard);

        // ===== Card: Log =====
        LinearLayout logCard = card();

        FrameLayout logHeader = new FrameLayout(this);
        TextView logTitle = sectionTitle("Log");
        FrameLayout.LayoutParams logTitleLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        logHeader.addView(logTitle, logTitleLp);
        TextView logTag = textView(tx("Live", "Ao vivo"), 11.5f, SUCCESS,
                Typeface.NORMAL, "sans-serif-medium");
        FrameLayout.LayoutParams logTagLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL);
        logHeader.addView(logTag, logTagLp);
        logCard.addView(logHeader);
        logCard.addView(desc(tx("Recent activity — swipe inside to scroll.",
                "Atividade recente — deslize dentro para rolar.")));

        logScroll = new LogScrollView(this);
        logScroll.setBackgroundResource(R.drawable.bg_log);
        logScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        logScroll.setClipToOutline(true);
        logScroll.setNestedScrollingEnabled(true);
        logScroll.setVerticalScrollBarEnabled(true);
        logScroll.setScrollbarFadingEnabled(false);
        logScroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        logScroll.setScrollBarSize(dp(5));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            logScroll.setVerticalScrollbarThumbDrawable(
                    getDrawable(R.drawable.scrollbar_thumb));
            logScroll.setVerticalScrollbarTrackDrawable(
                    getDrawable(R.drawable.scrollbar_track));
        }

        logView = textView(tx("Ready.\n", "Pronto.\n"), 11.5f, Color.parseColor("#A7F3D0"),
                Typeface.NORMAL, "monospace");
        logView.setLineSpacing(dp(3), 1f);
        logView.setPadding(dp(14), dp(14), dp(20), dp(14));
        logScroll.addView(logView, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
        logLp.topMargin = dp(12);
        logCard.addView(logScroll, logLp);
        addCard(root, logCard);

        // ===== Warning =====
        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.setGravity(Gravity.TOP);
        foot.setBackgroundResource(R.drawable.bg_warning);
        foot.setPadding(dp(14), dp(13), dp(14), dp(13));

        ImageView warnIcon = iconView(R.drawable.ic_warning, DANGER);
        LinearLayout.LayoutParams warnIconLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        warnIconLp.topMargin = dp(1);
        warnIconLp.rightMargin = dp(10);
        foot.addView(warnIcon, warnIconLp);

        TextView footText = textView(
                tx("Warning: changing FFlags modifies the client and may result in a ban. Use an alternate account.",
                        "Aviso: modificar FFlags altera o cliente e pode resultar em ban. Use uma conta alternativa."),
                12f, DANGER, Typeface.NORMAL, "sans-serif");
        footText.setLineSpacing(dp(2), 1f);
        foot.addView(footText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footLp.bottomMargin = dp(12);
        root.addView(foot, footLp);

        // ===== Dock =====
        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackgroundResource(R.drawable.bg_dock);
        dock.setPadding(dp(14), dp(10), dp(14), dp(6));

        LinearLayout applyBar = new LinearLayout(this);
        applyBar.setOrientation(LinearLayout.HORIZONTAL);
        applyBar.setGravity(Gravity.CENTER_VERTICAL);
        applyBar.setBackgroundResource(R.drawable.bg_apply_bar);
        applyBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        applyBar.setClickable(true);
        applyBar.setOnClickListener(v -> applyFlags());

        FrameLayout play = new FrameLayout(this);
        play.setBackgroundResource(R.drawable.bg_play_circle);
        ImageView playIcon = iconView(R.drawable.ic_play, ACCENT_SOFT);
        FrameLayout.LayoutParams playIconLp = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER);
        playIconLp.leftMargin = dp(2);
        play.addView(playIcon, playIconLp);
        applyBar.addView(play, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout applyTexts = new LinearLayout(this);
        applyTexts.setOrientation(LinearLayout.VERTICAL);
        applyTexts.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams atLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        atLp.leftMargin = dp(12);
        TextView applyTitle = textView(tx("Apply and close Roblox", "Aplicar e fechar Roblox"), 15f, ON_ACCENT,
                Typeface.BOLD, "sans-serif");
        applyTexts.addView(applyTitle);
        dockStatus = textView(tx("Loading flags...", "Carregando flags..."), 11.5f, DOCK_SUB,
                Typeface.NORMAL, "sans-serif");
        dockStatus.setPadding(0, dp(1), 0, 0);
        dockStatus.setSingleLine(true);
        dockStatus.setEllipsize(android.text.TextUtils.TruncateAt.END);
        applyTexts.addView(dockStatus);
        applyBar.addView(applyTexts, atLp);

        ImageView chevron = iconView(R.drawable.ic_chevron_right, ON_ACCENT);
        applyBar.addView(chevron, new LinearLayout.LayoutParams(dp(30), dp(40)));

        dock.addView(applyBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        int[] icons = new int[]{
                R.drawable.ic_tab_home,
                R.drawable.ic_tab_settings,
                R.drawable.ic_tab_flags,
                R.drawable.ic_tab_system,
                R.drawable.ic_tab_more
        };
        String[] labels = new String[]{
                tx("Home", "Início"), tx("Roblox", "Roblox"), tx("Flags", "Flags"),
                tx("Files", "Arquivo"), tx("Log", "Log")
        };
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClickable(true);
            item.setContentDescription(labels[i]);
            item.setOnClickListener(v -> onNavClick(idx));

            FrameLayout iconBox = new FrameLayout(this);
            ImageView iv = new ImageView(this);
            iv.setImageResource(icons[i]);
            iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(22), dp(22));
            ilp.gravity = Gravity.CENTER;
            iconBox.addView(iv, ilp);
            item.addView(iconBox, new LinearLayout.LayoutParams(dp(56), dp(32)));

            TextView label = textView(labels[i], 11f, NAV_IDLE,
                    Typeface.NORMAL, "sans-serif");
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(3), 0, 0);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            item.addView(label);

            nav.addView(item, new LinearLayout.LayoutParams(
                    0, dp(60), 1f));

            navIcons[i] = iconBox;
            navIconViews[i] = iv;
            navLabels[i] = label;
        }
        dock.addView(nav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60)));

        screen.addView(mainScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        screen.addView(dock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // section targets for bottom nav
        sectionViews[0] = null;
        sectionViews[1] = deviceCard;
        sectionViews[2] = flagsCard;
        sectionViews[3] = fileCard;
        sectionViews[4] = logCard;

        // ===== Listeners =====
        presetSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressPresetLoad) return;
                applyBuiltinPreset(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        customPresetSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressPresetLoad) return;
                onPresetSelected(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        editor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateEditorMeta();
            }
        });

        setContentView(screen);
        setActiveTab(0);

        mainScroll.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            int probe = scrollY + dp(130);
            int idx = 0;
            for (int i = 1; i < sectionViews.length; i++) {
                if (sectionViews[i] != null && sectionViews[i].getTop() <= probe) {
                    idx = i;
                }
            }
            if (idx != activeTab) setActiveTab(idx);
        });

        // Hide bottom dock while keyboard is open so the JSON editor has room.
        final View decor = getWindow().getDecorView();
        decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            Rect r = new Rect();
            decor.getWindowVisibleDisplayFrame(r);
            int fullH = decor.getHeight();
            if (fullH <= 0) return;
            int visibleH = r.bottom - r.top;
            boolean kbOpen = (fullH - visibleH) > fullH * 0.16f;
            int want = kbOpen ? View.GONE : View.VISIBLE;
            if (dock.getVisibility() != want) dock.setVisibility(want);
        });

        editor.clearFocus();
        mainScroll.post(() -> mainScroll.scrollTo(0, 0));
    }

    private void onNavClick(int idx) {
        hideKeyboard();
        setActiveTab(idx);
        if (mainScroll == null) return;
        View target = idx == 0 ? null : sectionViews[idx];
        int y = target == null ? 0 : Math.max(0, target.getTop() - dp(12));
        mainScroll.smoothScrollTo(0, y);
    }

    private void setActiveTab(int idx) {
        activeTab = idx;
        for (int i = 0; i < navIcons.length; i++) {
            boolean on = i == idx;
            if (navIcons[i] == null) continue;
            navIcons[i].setBackgroundResource(on ? R.drawable.bg_nav_active : 0);
            int color = on ? ACCENT_SOFT : NAV_IDLE;
            navIconViews[i].setColorFilter(color);
            navLabels[i].setTextColor(color);
            navLabels[i].setTypeface(Typeface.create(
                    on ? "sans-serif-medium" : "sans-serif",
                    Typeface.NORMAL));
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && editor != null) {
                imm.hideSoftInputFromWindow(editor.getWindowToken(), 0);
            }
            if (editor != null) editor.clearFocus();
        } catch (Exception ignored) {
        }
    }

    private void loadPrefs() {
        SharedPreferences prefs = getSharedPreferences("fflag_injector", MODE_PRIVATE);
        int optPos = prefs.getInt("opt_level", 1);
        if (optPos < 0 || optPos >= presetJsons.length) optPos = 1;
        String savedCustom = prefs.getString("custom_preset", "");
        int customPos = 0;
        if (savedCustom != null && !savedCustom.isEmpty()) {
            int found = presetOptionNames.indexOf(savedCustom);
            if (found > 0) customPos = found;
        }
        String saved = prefs.getString("json", null);
        if (saved == null || saved.trim().isEmpty()) {
            saved = presetJsons[optPos];
        }
        settingText = true;
        editor.setText(saved);
        settingText = false;
        fpsPropCheck.setChecked(prefs.getBoolean("fps_prop", false));

        suppressPresetLoad = true;
        if (presetSpinner != null) presetSpinner.setSelection(optPos, false);
        if (customPresetSpinner != null) {
            customPresetSpinner.setSelection(customPos, false);
        }
        updateDeletePresetVisibility(customPos);
        releasePresetSuppressAfterLayout();
        updateEditorMeta();
    }

    private void releasePresetSuppressAfterLayout() {
        final View decor = getWindow().getDecorView();
        decor.getViewTreeObserver().addOnGlobalLayoutListener(
                new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (decor.getViewTreeObserver().isAlive()) {
                            decor.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        }
                        suppressPresetLoad = false;
                    }
                });
    }

    private void savePrefs() {
        if (editor == null || presetSpinner == null || fpsPropCheck == null) return;
        int optPos = presetSpinner.getSelectedItemPosition();
        if (optPos < 0 || optPos >= presetJsons.length) optPos = 1;
        String customName = selectedCustomPresetName == null ? "" : selectedCustomPresetName;
        getSharedPreferences("fflag_injector", MODE_PRIVATE)
                .edit()
                .putString("json", editor.getText().toString())
                .putBoolean("fps_prop", fpsPropCheck.isChecked())
                .putInt("opt_level", optPos)
                .putString("custom_preset", customName)
                .commit();
    }

    private void updateEditorMeta() {
        if (editor == null || flagCountText == null || editorValidText == null) {
            return;
        }
        String raw = editor.getText().toString().trim();
        if (raw.isEmpty()) {
            flagCount = 0;
            jsonValid = true;
            flagCountText.setText("0");
            editorValidText.setText(tx("Empty → {}", "Vazio → {}"));
            editorValidText.setTextColor(MUTED);
            updateDockStatus();
            return;
        }
        try {
            JSONObject obj = new JSONObject(raw);
            int n = 0;
            Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                it.next();
                n++;
            }
            flagCount = n;
            jsonValid = true;
            flagCountText.setText(String.valueOf(n));
            editorValidText.setText(tx("Valid JSON", "JSON válido"));
            editorValidText.setTextColor(SUCCESS);
        } catch (Exception e) {
            flagCount = 0;
            jsonValid = false;
            flagCountText.setText("—");
            editorValidText.setText(tx("Invalid JSON", "JSON inválido"));
            editorValidText.setTextColor(DANGER);
        }
        updateDockStatus();
    }

    private void updateDockStatus() {
        if (dockStatus == null) return;
        if (!jsonValid) {
            dockStatus.setText(tx("Invalid JSON • fix it before applying",
                    "JSON inválido • corrija para aplicar"));
            dockStatus.setTextColor(DOCK_INVALID);
            return;
        }
        String flags = flagCount + (flagCount == 1
                ? tx(" flag ready", " flag pronta")
                : tx(" flags ready", " flags prontas"));
        String rootStatus = !rootChecked
                ? tx("checking root", "verificando root")
                : (rootOk ? tx("root OK", "root OK")
                        : tx("root unavailable", "root indisponível"));
        dockStatus.setText(flags + " • " + rootStatus);
        dockStatus.setTextColor(DOCK_SUB);
    }

    private void appendLog(String text) {
        if (logView == null) return;
        logView.append(text);
        if (logScroll != null) {
            logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    // =========================
    // Presets (built-in + imported/saved by the user)
    // =========================

    private void loadUserPresets() {
        userPresetNames.clear();
        userPresetJsons.clear();
        String raw = getSharedPreferences(PRESET_PREFS, MODE_PRIVATE)
                .getString("presets", null);
        if (raw == null) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String name = o.optString("name", "").trim();
                String json = o.optString("json", "");
                if (!name.isEmpty() && !json.trim().isEmpty()
                        && !userPresetJsons.containsKey(name)) {
                    userPresetNames.add(name);
                    userPresetJsons.put(name, json);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void persistUserPresets() {
        try {
            JSONArray arr = new JSONArray();
            for (String name : userPresetNames) {
                JSONObject o = new JSONObject();
                o.put("name", name);
                o.put("json", userPresetJsons.get(name));
                arr.put(o);
            }
            getSharedPreferences(PRESET_PREFS, MODE_PRIVATE)
                    .edit()
                    .putString("presets", arr.toString())
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private void buildPresetOptions() {
        presetOptionNames.clear();
        presetOptionJsons.clear();
        presetOptionNames.add(tx("Select a saved preset", "Selecione um preset salvo"));
        presetOptionJsons.add(null);
        for (String name : userPresetNames) {
            presetOptionNames.add(name);
            presetOptionJsons.add(userPresetJsons.get(name));
        }
    }

    private void rebuildPresetSpinner(String selectName) {
        buildPresetOptions();
        if (customPresetAdapter != null) customPresetAdapter.notifyDataSetChanged();
        int idx = 0;
        if (selectName != null) {
            int found = presetOptionNames.indexOf(selectName);
            if (found >= 0) idx = found;
        }
        if (customPresetSpinner != null) {
            suppressPresetLoad = true;
            customPresetSpinner.setSelection(idx);
            suppressPresetLoad = false;
        }
        onPresetSelected(idx);
    }

    private void applyBuiltinPreset(int position) {
        if (position < 0 || position >= presetJsons.length || editor == null) return;
        String json = presetJsons[position];
        if (json != null && !editor.getText().toString().equals(json)) {
            settingText = true;
            editor.setText(json);
            settingText = false;
        }
        if (customPresetSpinner != null) {
            suppressPresetLoad = true;
            customPresetSpinner.setSelection(0);
            suppressPresetLoad = false;
        }
        updateDeletePresetVisibility(0);
        savePrefs();
    }

    private void onPresetSelected(int position) {
        if (position < 0 || position >= presetOptionJsons.size()) {
            updateDeletePresetVisibility(-1);
            return;
        }
        if (position > 0) {
            String json = presetOptionJsons.get(position);
            if (json != null && editor != null
                    && !editor.getText().toString().equals(json)) {
                settingText = true;
                editor.setText(json);
                settingText = false;
            }
        }
        updateDeletePresetVisibility(position);
        savePrefs();
    }

    private void updateDeletePresetVisibility(int position) {
        boolean custom = position > 0 && position < presetOptionJsons.size();
        selectedCustomPresetName = custom ? presetOptionNames.get(position) : null;
        if (deletePresetText != null) {
            deletePresetText.setVisibility(custom ? View.VISIBLE : View.GONE);
        }
    }

    private boolean isBuiltinPresetName(String name) {
        for (String n : presetNames) {
            if (n.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private String uniquePresetName(String base) {
        String name = base;
        int n = 2;
        while (userPresetJsons.containsKey(name) || isBuiltinPresetName(name)) {
            name = base + " (" + n + ")";
            n++;
        }
        return name;
    }

    private void saveUserPreset(String name, String json) {
        if (!userPresetJsons.containsKey(name)) {
            userPresetNames.add(name);
        }
        userPresetJsons.put(name, json);
        persistUserPresets();
    }

    private void saveCurrentAsPreset() {
        final String raw = editor.getText().toString().trim();
        if (raw.isEmpty()) {
            toast(tx("JSON is empty. Type or paste JSON first.",
                    "JSON vazio. Digite ou cole o JSON primeiro."));
            return;
        }
        final String normalized;
        try {
            normalized = new JSONObject(raw).toString(2);
        } catch (Exception e) {
            toast(tx("Invalid JSON: ", "JSON inválido: ") + e.getMessage());
            return;
        }

        final EditText input = new EditText(this);
        input.setHint(tx("e.g. My FPS preset", "Ex.: Meu preset de FPS"));
        input.setHintTextColor(MUTED2);
        input.setTextColor(TEXT);
        input.setTextSize(14f);
        input.setSingleLine(true);
        input.setBackgroundResource(R.drawable.bg_dialog_input);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(22), dp(10), dp(22), 0);
        wrap.addView(input, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this, R.style.PurpleDialog)
                .setTitle(tx("Save preset", "Salvar preset"))
                .setMessage(tx("This JSON will be saved so you can select it later.",
                        "Este JSON ficará salvo na lista de presets para você selecionar depois."))
                .setView(wrap)
                .setPositiveButton(tx("Save", "Salvar"), (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) name = tx("My preset", "Meu preset");
                    name = uniquePresetName(name);
                    saveUserPreset(name, normalized);
                    rebuildPresetSpinner(name);
                    toast(tx("Preset saved: ", "Preset salvo: ") + name);
                })
                .setNegativeButton(tx("Cancel", "Cancelar"), null)
                .show();
    }

    private void confirmDeletePreset() {
        final String name = selectedCustomPresetName;
        if (name == null) return;
        new AlertDialog.Builder(this, R.style.PurpleDialog)
                .setTitle(tx("Delete preset?", "Excluir preset?"))
                .setMessage(tx("\"" + name + "\" will be removed from saved presets.",
                        "\"" + name + "\" será removido da lista de presets."))
                .setPositiveButton(tx("Delete", "Excluir"), (dialog, which) -> {
                    userPresetNames.remove(name);
                    userPresetJsons.remove(name);
                    persistUserPresets();
                    selectedCustomPresetName = null;
                    rebuildPresetSpinner(null);
                    toast(tx("Preset deleted.", "Preset excluído."));
                })
                .setNegativeButton(tx("Cancel", "Cancelar"), null)
                .show();
    }

    private void importJsonFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/json", "text/plain", "application/octet-stream"
        });
        try {
            startActivityForResult(intent, REQUEST_IMPORT_JSON);
        } catch (Exception e) {
            toast(tx("No file manager found.", "Nenhum gerenciador de arquivos encontrado."));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMPORT_JSON && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            handleImportUri(data.getData());
        }
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null) return n;
            }
        } catch (Exception ignored) {
        }
        String p = uri.getLastPathSegment();
        if (p != null) {
            int slash = p.lastIndexOf('/');
            if (slash >= 0) p = p.substring(slash + 1);
        }
        return p;
    }

    private void handleImportUri(final Uri uri) {
        new Thread(() -> {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) throw new IOException("empty file");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                int total = 0;
                while ((n = is.read(buf)) != -1) {
                    total += n;
                    if (total > MAX_IMPORT_BYTES) throw new IOException("file too large");
                    out.write(buf, 0, n);
                }
                String text = new String(out.toByteArray(), StandardCharsets.UTF_8).trim();
                if (text.startsWith("\uFEFF")) text = text.substring(1).trim();
                final String pretty = new JSONObject(text).toString(2);

                String name = queryDisplayName(uri);
                if (name == null || name.trim().isEmpty()) name = tx("Imported", "Importado");
                name = name.trim();
                if (name.toLowerCase(Locale.ROOT).endsWith(".json")) {
                    name = name.substring(0, name.length() - 5).trim();
                }
                if (name.isEmpty()) name = tx("Imported", "Importado");
                final String baseName = name;

                runOnUiThread(() -> {
                    String unique = uniquePresetName(baseName);
                    saveUserPreset(unique, pretty);
                    rebuildPresetSpinner(unique);
                    appendLog("=== " + tx("Import preset", "Importar preset") + " ===\n" + unique + "\n\n");
                    toast(tx("Preset imported: ", "Preset importado: ") + unique);
                });
            } catch (Exception e) {
                toast(tx("The file does not contain valid JSON.",
                        "O arquivo não contém um JSON válido."));
            }
        }).start();
    }

    // =========================
    // Presets
    // =========================

    private String jsonOf(Object... kv) {
        try {
            JSONObject o = new JSONObject();
            for (int i = 0; i + 1 < kv.length; i += 2) {
                o.put(String.valueOf(kv[i]), kv[i + 1]);
            }
            return o.toString(2);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String merge(String a, String b) {
        try {
            JSONObject oa = new JSONObject(a);
            JSONObject ob = new JSONObject(b);
            Iterator<String> it = ob.keys();
            while (it.hasNext()) {
                String k = it.next();
                oa.put(k, ob.get(k));
            }
            return oa.toString(2);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String presetLowOptimization() {
        return jsonOf(
                "DFIntTaskSchedulerTargetFps", 60,
                "DFFlagReduceCPUWhenBG", true,
                "FFlagPreloadAllFonts", true
        );
    }

    private String presetMediumOptimization() {
        return jsonOf(
                "DFIntTaskSchedulerTargetFps", 90,
                "DFFlagReduceCPUWhenBG", true,
                "FFlagPreloadAllFonts", true,
                "FFlagFastGPULightCulling3", true,
                "DFIntS2PhysicsSenderRate", 60,
                "DFIntRakNetMtuValue1InBytes", 1200
        );
    }

    private String presetHighOptimization() {
        return jsonOf(
                "DFIntTaskSchedulerTargetFps", 120,
                "DFFlagReduceCPUWhenBG", true,
                "FFlagPreloadAllFonts", true,
                "FFlagFastGPULightCulling3", true,
                "FIntSimWorldTaskQueueParallelTasks", 6,
                "FIntSmoothClusterTaskQueueMaxParallelTasks", 6,
                "DFIntMegaReplicatorNumParallelTasks", 4,
                "DFIntReplicationDataCacheNumParallelTasks", 4,
                "DFIntS2PhysicsSenderRate", 60,
                "DFIntPhysicsSenderMaxBandwidthBps", 75000,
                "DFIntRakNetMtuValue1InBytes", 1200,
                "DFIntRakNetNakResendDelayRttPercent", 50,
                "DFFlagRakNetUseSlidingWindow4", true
        );
    }

    // =========================
    // Root / shell
    // =========================

    private static String readStream(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private String runSu(String cmd) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"/system/bin/su", "-c", cmd});
            String out = readStream(p.getInputStream());
            String err = readStream(p.getErrorStream());
            p.waitFor();
            String all = (out + "\n" + err).trim();
            return all;
        } catch (Exception e) {
            return tx("ERROR: ", "ERRO: ") + e;
        }
    }

    private String runSuWithInput(String cmd, String input) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"/system/bin/su", "-c", cmd});
            OutputStream os = p.getOutputStream();
            os.write(input.getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();
            String out = readStream(p.getInputStream());
            String err = readStream(p.getErrorStream());
            p.waitFor();
            return (out + "\n" + err).trim();
        } catch (Exception e) {
            return tx("ERROR: ", "ERRO: ") + e;
        }
    }

    private List<String> detectPackages() {
        List<String> result = new ArrayList<>();
        try {
            PackageManager pm = getPackageManager();
            List<PackageInfo> list = pm.getInstalledPackages(0);
            for (PackageInfo pi : list) {
                String name = pi.packageName;
                if (name.toLowerCase(Locale.ROOT).contains("roblox")
                        && !result.contains(name)) {
                    result.add(name);
                }
            }
        } catch (Exception ignored) {
        }

        String shellOut = runSu("pm list packages 2>/dev/null | grep -i roblox");
        for (String line : shellOut.split("\\r?\\n")) {
            line = line.trim();
            if (line.startsWith("package:")) {
                String name = line.substring("package:".length());
                if (!result.contains(name)) {
                    result.add(name);
                }
            }
        }

        if (result.isEmpty()) {
            result.add(DEFAULT_PKG);
        }
        return result;
    }

    private void refreshRobloxAndRoot() {
        new Thread(() -> {
            String id = runSu("id");
            boolean ready = id.contains("uid=0");
            List<String> pkgs = detectPackages();
            String procs = runSu("ps -A 2>/dev/null | grep -i roblox");

            runOnUiThread(() -> {
                rootOk = ready;
                rootChecked = true;
                robloxPkgs.clear();
                robloxPkgs.addAll(pkgs);
                pkgAdapter.notifyDataSetChanged();
                int idx = robloxPkgs.indexOf(DEFAULT_PKG);
                if (idx >= 0) pkgSpinner.setSelection(idx);

                String pkgText = String.join(", ", pkgs);
                status.setText(ready
                        ? tx("Root connected", "Root conectado")
                        : tx("Root disconnected", "Root desconectado"));
                status.setTextColor(TEXT_SOFT);
                statusDot.getBackground().mutate().setTint(ready ? SUCCESS : DANGER);
                updateDockStatus();

                appendLog("=== " + tx("Detection", "Detecção") + " ===\n");
                appendLog(tx("Root check: ", "Verificação root: ") + (ready ? "OK" : tx("unavailable", "indisponível")) + "\n");
                appendLog(tx("id: ", "id: ") + id + "\n");
                appendLog(tx("packages: ", "pacotes: ") + pkgText + "\n");
                appendLog(tx("processes:\n", "processos:\n")
                        + (procs.isEmpty() ? tx("(none)", "(nenhum)") : procs) + "\n\n");
            });
        }).start();
    }

    // =========================
    // Ações
    // =========================

    private String selectedPackage() {
        Object item = pkgSpinner.getSelectedItem();
        if (item == null) return DEFAULT_PKG;
        String s = item.toString().trim();
        return s.isEmpty() ? DEFAULT_PKG : s;
    }

    private void applyFlags() {
        final String raw = editor.getText().toString().trim();
        final String json = raw.isEmpty() ? "{}" : raw;

        try {
            new JSONObject(json);
        } catch (Exception e) {
            toast(tx("Invalid JSON: ", "JSON inválido: ") + e.getMessage());
            return;
        }

        hideKeyboard();
        savePrefs();
        final String pkg = selectedPackage();
        final boolean prop = fpsPropCheck.isChecked();

        new Thread(() -> {
            StringBuilder sb = new StringBuilder();

            sb.append(runSu("if [ -f " + FLAGS_PATH + " ]; then cp -f "
                    + FLAGS_PATH + " " + BACKUP_PATH + "; echo backup_ok; else echo sem_backup; fi"));
            sb.append("\n");

            String writeCmd = "mkdir -p /data/local/tmp; cat > " + FLAGS_PATH
                    + ".new && mv -f " + FLAGS_PATH + ".new " + FLAGS_PATH
                    + " && chmod 0644 " + FLAGS_PATH;
            String writeOut = runSuWithInput(writeCmd, json);
            if (!writeOut.isEmpty()) sb.append(writeOut).append("\n");

            String propOut = runSu("setprop " + FPS_PROP + " " + (prop ? "true" : "false"));
            if (!propOut.isEmpty()) sb.append(propOut).append("\n");

            String stopOut = runSu("am force-stop " + pkg);
            if (!stopOut.isEmpty()) sb.append(stopOut).append("\n");

            String verify = runSu("cat " + FLAGS_PATH + " 2>/dev/null");
            String propNow = runSu("getprop " + FPS_PROP);

            runOnUiThread(() -> {
                appendLog("=== " + tx("Apply", "Aplicar") + " ===\n");
                appendLog(tx("package: ", "pacote: ") + pkg + "\n");
                appendLog(sb.toString());
                appendLog(tx("current property: ", "prop agora: ") + propNow.trim() + "\n");
                appendLog(tx("current file:\n", "arquivo agora:\n") + verify + "\n\n");
                toast(tx("Flags applied. Roblox closed.", "Flags aplicadas. Roblox fechado."));
            });
        }).start();
    }

    private void readFlags() {
        new Thread(() -> {
            String out = runSu("cat " + FLAGS_PATH + " 2>/dev/null");
            String prop = runSu("getprop " + FPS_PROP);
            String procs = runSu("ps -A 2>/dev/null | grep -i roblox");

            runOnUiThread(() -> {
                if (!out.isEmpty() && !out.startsWith("ERROR") && !out.startsWith("ERRO")) {
                    String pretty;
                    try {
                        pretty = new JSONObject(out).toString(2);
                    } catch (Exception e) {
                        pretty = out;
                    }
                    settingText = true;
                    editor.setText(pretty);
                    settingText = false;
                }
                appendLog("=== " + tx("Read flags", "Ler flags") + " ===\n");
                appendLog(tx("file:\n", "arquivo:\n")
                        + (out.isEmpty() ? tx("(empty/not found)", "(vazio/inexistente)") : out) + "\n");
                appendLog(tx("property: ", "prop: ") + prop.trim() + "\n");
                appendLog(tx("processes:\n", "processos:\n")
                        + (procs.isEmpty() ? tx("(none)", "(nenhum)") : procs) + "\n\n");
            });
        }).start();
    }

    private void backupFlags() {
        new Thread(() -> {
            String out = runSu("if [ -f " + FLAGS_PATH + " ]; then cp -f " + FLAGS_PATH
                    + " " + BACKUP_PATH + " && echo backup_ok; else echo no_file; fi");
            runOnUiThread(() -> {
                appendLog("=== " + tx("Backup", "Backup") + " ===\n" + out + "\n\n");
                toast(out.contains("backup_ok") ? tx("Backup saved.", "Backup salvo.")
                        : tx("Nothing to back up.", "Nada para backup."));
            });
        }).start();
    }

    private void restoreFlags() {
        final String pkg = selectedPackage();
        new Thread(() -> {
            String out = runSu("if [ -f " + BACKUP_PATH + " ]; then cp -f " + BACKUP_PATH
                    + " " + FLAGS_PATH + " && chmod 0644 " + FLAGS_PATH
                    + " && am force-stop " + pkg + " && echo restore_ok; else echo sem_backup; fi");
            runOnUiThread(() -> {
                appendLog("=== " + tx("Restore", "Restaurar") + " ===\n" + out + "\n\n");
                if (out.contains("restore_ok")) {
                    readFlags();
                    toast(tx("Backup restored. Roblox closed.", "Backup restaurado. Roblox fechado."));
                } else {
                    toast(tx("No backup found.", "Nenhum backup encontrado."));
                }
            });
        }).start();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this, R.style.PurpleDialog)
                .setTitle(tx("Clear flags?", "Limpar flags?"))
                .setMessage(tx("Remove " + FLAGS_PATH + ", disables the FPS property, and closes Roblox.",
                        "Remove " + FLAGS_PATH + ", desativa a propriedade de FPS e fecha o Roblox."))
                .setPositiveButton(tx("Clear", "Limpar"), (dialog, which) -> clearFlags())
                .setNegativeButton(tx("Cancel", "Cancelar"), null)
                .show();
    }

    private void clearFlags() {
        final String pkg = selectedPackage();
        new Thread(() -> {
            String out = runSu("rm -f " + FLAGS_PATH + "; setprop " + FPS_PROP
                    + " false; am force-stop " + pkg + "; echo cleared");
            runOnUiThread(() -> {
                settingText = true;
                editor.setText("{}");
                settingText = false;
                appendLog("=== " + tx("Clear", "Limpar") + " ===\n" + out + "\n\n");
                toast(tx("Flags removed. Roblox closed.", "Flags removidas. Roblox fechado."));
            });
        }).start();
    }

    private void copyJson() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText("fflags", editor.getText().toString()));
        toast(tx("JSON copied.", "JSON copiado."));
    }

    private void pasteJson() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            toast(tx("Clipboard is empty.", "Clipboard vazio."));
            return;
        }
        CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (text == null) {
            toast(tx("Clipboard is empty.", "Clipboard vazio."));
            return;
        }
        settingText = true;
        editor.setText(text.toString());
        settingText = false;
        toast(tx("JSON pasted.", "JSON colado."));
    }

    private void toast(final String msg) {
        runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onPause() {
        savePrefs();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pkgAdapter != null) {
            refreshRobloxAndRoot();
        }
    }

    /**
     * LogScrollView: ao arrastar dentro do log, rola o proprio log
     * em vez de arrastar o ScrollView pai.
     */
    private static class LogScrollView extends ScrollView {
        LogScrollView(Context context) {
            super(context);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (getParent() != null && action == MotionEvent.ACTION_DOWN) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            boolean handled = super.dispatchTouchEvent(event);
            if (getParent() != null
                    && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            return handled;
        }
    }

    /**
     * EditText do JSON: tocar edita; arrastar na vertical rola o proprio
     * editor (com barra de rolagem) sem arrastar a tela inteira.
     */
    private static class EditorScrollEditText extends EditText {
        private final int touchSlop;
        private float downY;
        private float lastY;
        private boolean dragging;

        EditorScrollEditText(Context context) {
            super(context);
            this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        }

        private void disallowParentIntercept(boolean disallow) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(disallow);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY = event.getY();
                    lastY = downY;
                    dragging = false;
                    disallowParentIntercept(true);
                    super.onTouchEvent(event);
                    return true;

                case MotionEvent.ACTION_MOVE:
                    if (!dragging) {
                        float dy = event.getY() - downY;
                        if (Math.abs(dy) > touchSlop) {
                            dragging = true;
                            lastY = event.getY();
                            MotionEvent cancel = MotionEvent.obtain(event);
                            cancel.setAction(MotionEvent.ACTION_CANCEL);
                            super.onTouchEvent(cancel);
                            cancel.recycle();
                        }
                    }
                    if (dragging) {
                        float y = event.getY();
                        int delta = Math.round(lastY - y);
                        if (delta != 0) {
                            scrollBy(0, delta);
                            lastY = y;
                        }
                        return true;
                    }
                    return super.onTouchEvent(event);

                case MotionEvent.ACTION_UP:
                    if (dragging) {
                        dragging = false;
                        disallowParentIntercept(false);
                        return true;
                    }
                    boolean handled = super.onTouchEvent(event);
                    disallowParentIntercept(false);
                    return handled;

                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    disallowParentIntercept(false);
                    return super.onTouchEvent(event);

                default:
                    return super.onTouchEvent(event);
            }
        }
    }
}
