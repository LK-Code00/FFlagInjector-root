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
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final String FLAGS_PATH = "/data/local/tmp/ClientAppSettings.json";
    private static final String BACKUP_PATH = "/data/local/tmp/ClientAppSettings.json.bak";
    private static final String FPS_PROP = "debug.graphics.game_default_frame_rate.disabled";
    private static final String DEFAULT_PKG = "com.roblox.client";
    private static final String PRESET_PREFS = "fflag_injector_presets";
    private static final int REQUEST_IMPORT_JSON = 1001;
    private static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;

    private static final int BG = Color.parseColor("#0D0C11");
    private static final int CARD = Color.parseColor("#19181E");
    private static final int TEXT = Color.parseColor("#F2F1F5");
    private static final int TEXT_SOFT = Color.parseColor("#D4D2DC");
    private static final int MUTED = Color.parseColor("#A4A2AF");
    private static final int MUTED2 = Color.parseColor("#85828F");
    private static final int ACCENT = Color.parseColor("#9B7BFF");
    private static final int ACCENT_SOFT = Color.parseColor("#C4B5FD");
    private static final int SUCCESS = Color.parseColor("#86EFAC");
    private static final int DANGER = Color.parseColor("#FCA5A5");
    private static final int NAV_IDLE = Color.parseColor("#8E8C99");
    private static final int DOCK_SUB = Color.parseColor("#9A97A8");

    private EditText editor;
    private ScrollView mainScroll;
    private ScrollView logScroll;
    private TextView status;
    private TextView logView;
    private TextView flagCountText;
    private TextView editorValidText;
    private TextView dockStatus;
    private TextView deletePresetText;
    private Spinner pkgSpinner;
    private Spinner presetSpinner;
    private CheckBox fpsPropCheck;
    private LinearLayout dock;

    private final List<String> robloxPkgs = new ArrayList<>();
    private ArrayAdapter<String> pkgAdapter;
    private String[] presetNames;
    private String[] presetJsons;
    private ArrayAdapter<String> presetAdapter;
    private final List<String> presetOptionNames = new ArrayList<>();
    private final List<String> presetOptionJsons = new ArrayList<>();
    private final List<String> userPresetNames = new ArrayList<>();
    private final LinkedHashMap<String, String> userPresetJsons = new LinkedHashMap<>();
    private String selectedCustomPresetName = null;
    private boolean suppressPresetLoad = false;

    private final View[] sectionViews = new View[5];
    private final FrameLayout[] navIcons = new FrameLayout[5];
    private final ImageView[] navIconViews = new ImageView[5];
    private final TextView[] navLabels = new TextView[5];
    private int activeTab = 0;

    private boolean settingText = false;
    private boolean shizukuOk = false;
    private boolean shizukuChecked = false;
    private int flagCount = 0;
    private boolean jsonValid = true;

    private final Shizuku.OnRequestPermissionResultListener shizukuPermissionListener =
            (requestCode, grantResult) -> refreshRobloxAndRoot();
    private final Shizuku.OnBinderReceivedListener shizukuBinderReceived =
            () -> refreshRobloxAndRoot();
    private final Shizuku.OnBinderDeadListener shizukuBinderDead =
            () -> refreshRobloxAndRoot();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        presetNames = new String[]{
                "Personalizado",
                "Full Potência (Ping + FPS)",
                "Completo (FPS + Ping)",
                "FPS Potente",
                "Ping / Interpolação",
                "Low End (60 FPS)",
                "Sem flags"
        };
        presetJsons = new String[]{
                null,
                presetFullPotencia(),
                presetCompleto(),
                presetFps(),
                presetPing(),
                presetLowEnd(),
                "{}"
        };
        loadUserPresets();

        buildUi();
        loadPrefs();
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener);
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderReceived);
        Shizuku.addBinderDeadListener(shizukuBinderDead);
        refreshRobloxAndRoot();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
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
        return textView(text, 19.5f, TEXT, Typeface.BOLD, "sans-serif");
    }

    private TextView desc(String text) {
        TextView tv = textView(text, 13f, MUTED, Typeface.NORMAL, "sans-serif");
        tv.setLineSpacing(dp(2), 1f);
        tv.setPadding(0, dp(7), 0, 0);
        return tv;
    }

    private TextView fieldLabel(String text) {
        TextView tv = textView(text, 11f, MUTED2, Typeface.NORMAL, "sans-serif-medium");
        tv.setAllCaps(true);
        tv.setLetterSpacing(0.1f);
        tv.setPadding(dp(2), dp(14), 0, dp(8));
        return tv;
    }

    private TextView hint(String text) {
        TextView tv = textView(text, 11.5f, MUTED2, Typeface.NORMAL, "sans-serif");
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
                v.setPadding(dp(16), dp(12), dp(16), dp(12));
                v.setSingleLine(true);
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
        box.setBackgroundResource(R.drawable.bg_search);

        sp.setAdapter(adapter);
        sp.setPopupBackgroundResource(R.drawable.bg_menu);
        sp.setBackground(null);
        sp.setPadding(0, 0, 0, 0);
        sp.setDropDownVerticalOffset(dp(4));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        slp.gravity = Gravity.CENTER_VERTICAL;
        box.addView(sp, slp);

        TextView arrow = new TextView(this);
        arrow.setText("▾");
        arrow.setTextColor(ACCENT_SOFT);
        arrow.setTextSize(16f);
        arrow.setGravity(Gravity.CENTER);
        arrow.setOnClickListener(v -> sp.performClick());
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(dp(42), dp(54));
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
        root.setPadding(dp(18), dp(24), dp(18), dp(20));
        mainScroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ===== Header =====
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(2), 0, dp(2), 0);

        TextView title = textView("FFLAG INJECTOR", 28f, TEXT, Typeface.BOLD, "sans-serif");
        title.setLetterSpacing(0.02f);
        header.addView(title);

        TextView subtitle = textView("FastFlags", 14f, ACCENT_SOFT,
                Typeface.NORMAL, "sans-serif-medium");
        subtitle.setPadding(0, dp(4), 0, 0);
        header.addView(subtitle);

        TextView tagline = textView("FastFlags via Shizuku • sem root no app.", 13f,
                MUTED, Typeface.NORMAL, "sans-serif");
        tagline.setPadding(0, dp(7), 0, 0);
        header.addView(tagline);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ===== Status =====
        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.HORIZONTAL);
        statusCard.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.setBackgroundResource(R.drawable.bg_card_dark);
        statusCard.setPadding(dp(16), dp(13), dp(16), dp(13));

        TextView statusDot = textView("●", 13f, ACCENT, Typeface.NORMAL, "sans-serif");
        statusDot.setPadding(0, 0, dp(10), 0);
        statusCard.addView(statusDot);

        status = textView("Verificando Shizuku e Roblox...", 12.5f, TEXT_SOFT,
                Typeface.NORMAL, "sans-serif");
        status.setLineSpacing(dp(2), 1f);
        statusCard.addView(status, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(18);
        statusLp.bottomMargin = dp(16);
        root.addView(statusCard, statusLp);

        // ===== Card: Dispositivo Roblox =====
        LinearLayout deviceCard = card();
        deviceCard.addView(sectionTitle("Dispositivo Roblox"));
        deviceCard.addView(desc("Detecta o Roblox instalado e o processo ativo."));
        deviceCard.addView(fieldLabel("Pacote Roblox"));

        pkgAdapter = spinnerAdapter(robloxPkgs);
        pkgSpinner = new Spinner(this);
        deviceCard.addView(spinnerBox(pkgSpinner, pkgAdapter), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button detectBtn = pillButton("Conectar Shizuku / detectar Roblox",
                R.drawable.bg_pill_outline, TEXT, false, v -> connectShizukuOrRefresh());
        addFullButton(deviceCard, detectBtn, 14, 52);
        addCard(root, deviceCard);

        // ===== Card: Flags =====
        LinearLayout flagsCard = card();

        LinearLayout flagsHeader = new LinearLayout(this);
        flagsHeader.setOrientation(LinearLayout.HORIZONTAL);
        flagsHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView flagsTitle = sectionTitle("FFlags Editor Pro");
        flagsHeader.addView(flagsTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        flagCountText = textView("0", 19f, MUTED, Typeface.NORMAL, "sans-serif-medium");
        flagsHeader.addView(flagCountText);
        flagsCard.addView(flagsHeader);

        flagsCard.addView(desc("Toque no JSON para editar e arraste para rolar a tela. Importe arquivos, salve presets e escolha na lista."));

        LinearLayout presetLabelRow = new LinearLayout(this);
        presetLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        presetLabelRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView presetLabel = fieldLabel("Preset rápido");
        presetLabelRow.addView(presetLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        deletePresetText = textView("Excluir preset", 11.5f,
                Color.parseColor("#F0A3AD"), Typeface.NORMAL, "sans-serif-medium");
        deletePresetText.setPadding(dp(8), dp(16), dp(2), dp(8));
        deletePresetText.setVisibility(View.GONE);
        deletePresetText.setOnClickListener(v -> confirmDeletePreset());
        presetLabelRow.addView(deletePresetText);
        flagsCard.addView(presetLabelRow);

        buildPresetOptions();
        presetSpinner = new Spinner(this);
        presetAdapter = spinnerAdapter(presetOptionNames);
        View presetBox = spinnerBox(presetSpinner, presetAdapter);
        flagsCard.addView(presetBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addButtonRow(flagsCard, 12, 50,
                pillButton("Importar arquivo", R.drawable.bg_pill_outline, TEXT, false, v -> importJsonFile()),
                pillButton("Salvar preset", R.drawable.bg_pill_outline, TEXT, false, v -> saveCurrentAsPreset())
        );

        flagsCard.addView(fieldLabel("JSON das flags"));

        editor = new DragScrollEditText(this, mainScroll);
        editor.setTextColor(TEXT);
        editor.setHintTextColor(MUTED2);
        editor.setHint("{\n  ...\n}");
        editor.setBackgroundResource(R.drawable.bg_editor_dark);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(13f);
        editor.setLineSpacing(dp(3), 1f);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setHorizontallyScrolling(false);
        editor.setVerticalScrollBarEnabled(false);
        editor.setOverScrollMode(View.OVER_SCROLL_NEVER);
        editor.setMinHeight(dp(250));
        editor.setPadding(dp(16), dp(14), dp(16), dp(14));

        flagsCard.addView(editor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(0, dp(9), 0, 0);
        TextView scrollHint = hint("↕ Toque para editar • arraste para rolar");
        metaRow.addView(scrollHint, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        editorValidText = textView("JSON válido", 11f, SUCCESS,
                Typeface.NORMAL, "sans-serif-medium");
        editorValidText.setPadding(dp(8), 0, 0, 0);
        metaRow.addView(editorValidText);
        flagsCard.addView(metaRow);

        addButtonRow(flagsCard, 14, 50,
                pillButton("Copiar JSON", R.drawable.bg_pill_outline, TEXT, false, v -> copyJson()),
                pillButton("Colar JSON", R.drawable.bg_pill_outline, TEXT, false, v -> pasteJson())
        );

        Button applyBtn = pillButton("Aplicar + fechar Roblox",
                R.drawable.bg_pill_primary, Color.WHITE, true, v -> applyFlags());
        addFullButton(flagsCard, applyBtn, 12, 54);
        addCard(root, flagsCard);

        // ===== Card: Arquivo e FPS =====
        LinearLayout fileCard = card();
        fileCard.addView(sectionTitle("Arquivo e FPS"));
        fileCard.addView(desc("Gerencia o ClientAppSettings.json e a prop de FPS."));

        fpsPropCheck = new CheckBox(this);
        fpsPropCheck.setText("Ativar prop de FPS (game_default_frame_rate.disabled)");
        fpsPropCheck.setTextColor(TEXT_SOFT);
        fpsPropCheck.setTextSize(13f);
        fpsPropCheck.setLineSpacing(dp(2), 1f);
        fpsPropCheck.setBackgroundResource(R.drawable.bg_check_row);
        fpsPropCheck.setPadding(dp(14), dp(13), dp(14), dp(13));
        int[][] tintStates = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        fpsPropCheck.setButtonTintList(new ColorStateList(
                tintStates, new int[]{ACCENT, Color.parseColor("#6F6D7C")}));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.topMargin = dp(14);
        fileCard.addView(fpsPropCheck, cbLp);

        addButtonRow(fileCard, 12, 50,
                pillButton("Ler flags", R.drawable.bg_pill_outline, TEXT, false, v -> readFlags()),
                pillButton("Backup", R.drawable.bg_pill_outline, TEXT, false, v -> backupFlags())
        );

        addButtonRow(fileCard, 10, 50,
                pillButton("Restaurar", R.drawable.bg_pill_outline, TEXT, false, v -> restoreFlags()),
                pillButton("Limpar", R.drawable.bg_pill_outline,
                        Color.parseColor("#F0A3AD"), false, v -> confirmClear())
        );
        addCard(root, fileCard);

        // ===== Card: Log =====
        LinearLayout logCard = card();

        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setOrientation(LinearLayout.HORIZONTAL);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView logTitle = sectionTitle("Log");
        logHeader.addView(logTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView logTag = textView("tempo real", 11.5f, MUTED2,
                Typeface.NORMAL, "sans-serif");
        logHeader.addView(logTag);
        logCard.addView(logHeader);
        logCard.addView(desc("Atividade recente do injector."));

        logScroll = new ScrollView(this);
        logScroll.setBackgroundResource(R.drawable.bg_log);
        logScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        logScroll.setClipToOutline(true);

        logView = textView("Pronto.\n", 11f, Color.parseColor("#A7F3D0"),
                Typeface.NORMAL, "monospace");
        logView.setLineSpacing(dp(2), 1f);
        logView.setPadding(dp(14), dp(14), dp(14), dp(14));
        logScroll.addView(logView, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(210));
        logLp.topMargin = dp(12);
        logCard.addView(logScroll, logLp);
        addCard(root, logCard);

        // ===== Warning =====
        TextView foot = textView(
                "Aviso: modificar FFlags é modificação de cliente e pode resultar em ban. Use conta alternativa.",
                11.5f, DANGER, Typeface.NORMAL, "sans-serif");
        foot.setLineSpacing(dp(2), 1f);
        foot.setBackgroundResource(R.drawable.bg_warning);
        foot.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footLp.bottomMargin = dp(10);
        root.addView(foot, footLp);

        // ===== Dock =====
        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackgroundResource(R.drawable.bg_dock);
        dock.setPadding(dp(14), dp(10), dp(14), dp(8));

        LinearLayout applyBar = new LinearLayout(this);
        applyBar.setOrientation(LinearLayout.HORIZONTAL);
        applyBar.setGravity(Gravity.CENTER_VERTICAL);
        applyBar.setBackgroundResource(R.drawable.bg_apply_bar);
        applyBar.setPadding(dp(12), dp(8), dp(10), dp(8));
        applyBar.setClickable(true);
        applyBar.setOnClickListener(v -> applyFlags());

        TextView play = textView("▶", 15f, Color.parseColor("#24124D"),
                Typeface.BOLD, "sans-serif");
        play.setGravity(Gravity.CENTER);
        play.setBackgroundResource(R.drawable.bg_play_circle);
        applyBar.addView(play, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout applyTexts = new LinearLayout(this);
        applyTexts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams atLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        atLp.leftMargin = dp(12);
        TextView applyTitle = textView("Aplicar e fechar Roblox", 15f, Color.WHITE,
                Typeface.BOLD, "sans-serif");
        applyTexts.addView(applyTitle);
        TextView applySub = textView("FFlag Injector • Shizuku", 11.5f,
                Color.parseColor("#EDE9FE"), Typeface.NORMAL, "sans-serif");
        applySub.setPadding(0, dp(1), 0, 0);
        applyTexts.addView(applySub);
        applyBar.addView(applyTexts, atLp);

        TextView chevron = textView("›", 24f, Color.WHITE, Typeface.BOLD, "sans-serif");
        chevron.setPadding(dp(6), 0, dp(6), 0);
        applyBar.addView(chevron);

        dock.addView(applyBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

        dockStatus = textView("Carregando flags...", 11.5f, DOCK_SUB,
                Typeface.NORMAL, "sans-serif");
        dockStatus.setGravity(Gravity.CENTER);
        dockStatus.setPadding(0, dp(8), 0, dp(4));
        dock.addView(dockStatus, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        int[] icons = new int[]{
                R.drawable.ic_tab_home,
                R.drawable.ic_tab_settings,
                R.drawable.ic_tab_flags,
                R.drawable.ic_tab_system,
                R.drawable.ic_tab_more
        };
        String[] labels = new String[]{"Início", "Roblox", "Flags", "Arquivo", "Log"};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClickable(true);
            item.setOnClickListener(v -> onNavClick(idx));

            FrameLayout iconBox = new FrameLayout(this);
            ImageView iv = new ImageView(this);
            iv.setImageResource(icons[i]);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(22), dp(22));
            ilp.gravity = Gravity.CENTER;
            iconBox.addView(iv, ilp);
            item.addView(iconBox, new LinearLayout.LayoutParams(dp(60), dp(30)));

            TextView label = textView(labels[i], 10.5f, NAV_IDLE,
                    Typeface.NORMAL, "sans-serif");
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(3), 0, 0);
            item.addView(label);

            nav.addView(item, new LinearLayout.LayoutParams(
                    0, dp(56), 1f));

            navIcons[i] = iconBox;
            navIconViews[i] = iv;
            navLabels[i] = label;
        }
        dock.addView(nav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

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
                if (!settingText && presetSpinner != null
                        && presetSpinner.getSelectedItemPosition() != 0) {
                    presetSpinner.setSelection(0);
                }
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
            int color = on ? Color.WHITE : NAV_IDLE;
            navIconViews[i].setColorFilter(color);
            navLabels[i].setTextColor(color);
            navLabels[i].setTypeface(Typeface.create("sans-serif",
                    on ? Typeface.BOLD : Typeface.NORMAL));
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
        String saved = prefs.getString("json", null);
        if (saved == null || saved.trim().isEmpty()) {
            saved = presetFullPotencia();
        }
        settingText = true;
        editor.setText(saved);
        settingText = false;
        fpsPropCheck.setChecked(prefs.getBoolean("fps_prop", false));
        updateEditorMeta();
    }

    private void savePrefs() {
        getSharedPreferences("fflag_injector", MODE_PRIVATE)
                .edit()
                .putString("json", editor.getText().toString())
                .putBoolean("fps_prop", fpsPropCheck.isChecked())
                .apply();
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
            editorValidText.setText("Vazio → {}");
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
            editorValidText.setText("JSON válido");
            editorValidText.setTextColor(SUCCESS);
        } catch (Exception e) {
            flagCount = 0;
            jsonValid = false;
            flagCountText.setText("—");
            editorValidText.setText("JSON inválido");
            editorValidText.setTextColor(DANGER);
        }
        updateDockStatus();
    }

    private void updateDockStatus() {
        if (dockStatus == null) return;
        if (!jsonValid) {
            dockStatus.setText("JSON inválido • corrija para aplicar");
            dockStatus.setTextColor(DANGER);
            return;
        }
        String flags = flagCount + (flagCount == 1 ? " flag pronta" : " flags prontas");
        String shizukuTxt = !shizukuChecked ? "verificando Shizuku"
                : (shizukuOk ? "Shizuku OK" : "Shizuku indisponível");
        dockStatus.setText(flags + " • " + shizukuTxt);
        dockStatus.setTextColor(flagCount == 0 ? MUTED2 : DOCK_SUB);
    }

    private void appendLog(String text) {
        if (logView == null) return;
        logView.append(text);
        if (logScroll != null) {
            logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    // =========================
    // Presets (built-in + importados/salvos pelo usuário)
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
        for (int i = 0; i < presetNames.length; i++) {
            presetOptionNames.add(presetNames[i]);
            presetOptionJsons.add(presetJsons[i]);
        }
        for (String name : userPresetNames) {
            presetOptionNames.add(name);
            presetOptionJsons.add(userPresetJsons.get(name));
        }
    }

    private void rebuildPresetSpinner(String selectName) {
        buildPresetOptions();
        if (presetAdapter != null) presetAdapter.notifyDataSetChanged();
        int idx = 0;
        if (selectName != null) {
            int found = presetOptionNames.indexOf(selectName);
            if (found >= 0) idx = found;
        }
        if (presetSpinner != null) {
            suppressPresetLoad = true;
            presetSpinner.setSelection(idx);
            suppressPresetLoad = false;
        }
        onPresetSelected(idx);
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
    }

    private void updateDeletePresetVisibility(int position) {
        boolean custom = position >= presetNames.length
                && position < presetOptionJsons.size();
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
            toast("JSON vazio. Digite ou cole o JSON primeiro.");
            return;
        }
        final String normalized;
        try {
            normalized = new JSONObject(raw).toString(2);
        } catch (Exception e) {
            toast("JSON inválido: " + e.getMessage());
            return;
        }

        final EditText input = new EditText(this);
        input.setHint("Ex.: Meu preset de FPS");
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
                .setTitle("Salvar preset")
                .setMessage("Este JSON ficará salvo na lista de presets para você selecionar depois.")
                .setView(wrap)
                .setPositiveButton("Salvar", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) name = "Meu preset";
                    name = uniquePresetName(name);
                    saveUserPreset(name, normalized);
                    rebuildPresetSpinner(name);
                    toast("Preset salvo: " + name);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmDeletePreset() {
        final String name = selectedCustomPresetName;
        if (name == null) return;
        new AlertDialog.Builder(this, R.style.PurpleDialog)
                .setTitle("Excluir preset?")
                .setMessage("\"" + name + "\" será removido da lista de presets.")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    userPresetNames.remove(name);
                    userPresetJsons.remove(name);
                    persistUserPresets();
                    selectedCustomPresetName = null;
                    rebuildPresetSpinner(null);
                    toast("Preset excluído.");
                })
                .setNegativeButton("Cancelar", null)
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
            toast("Nenhum gerenciador de arquivos encontrado.");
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
                if (is == null) throw new IOException("arquivo vazio");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                int total = 0;
                while ((n = is.read(buf)) != -1) {
                    total += n;
                    if (total > MAX_IMPORT_BYTES) throw new IOException("arquivo muito grande");
                    out.write(buf, 0, n);
                }
                String text = new String(out.toByteArray(), StandardCharsets.UTF_8).trim();
                if (text.startsWith("\uFEFF")) text = text.substring(1).trim();
                final String pretty = new JSONObject(text).toString(2);

                String name = queryDisplayName(uri);
                if (name == null || name.trim().isEmpty()) name = "Importado";
                name = name.trim();
                if (name.toLowerCase(Locale.ROOT).endsWith(".json")) {
                    name = name.substring(0, name.length() - 5).trim();
                }
                if (name.isEmpty()) name = "Importado";
                final String baseName = name;

                runOnUiThread(() -> {
                    String unique = uniquePresetName(baseName);
                    saveUserPreset(unique, pretty);
                    rebuildPresetSpinner(unique);
                    appendLog("=== Importar preset ===\n" + unique + "\n\n");
                    toast("Preset importado: " + unique);
                });
            } catch (Exception e) {
                toast("Arquivo não contém um JSON válido.");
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

    private String presetFps() {
        return jsonOf(
                "DFIntTaskSchedulerTargetFps", 120,
                "FFlagTaskSchedulerLimitTargetFpsTo2402", false,
                "FFlagTaskSchedulerLimitTargetFpsTo3000", false,
                "FFlagGameBasicSettingsFramerateCap5", false,
                "DFIntGraphicsQualityMaxFpsTarget", 0,
                "FFlagDisablePostFx", true,
                "FIntRenderShadowIntensity", 0,
                "FFlagDebugForceDisableShadows", true,
                "FFlagDisableLightingGlobalShadows", true,
                "FFlagRenderInitShadowmaps", false,
                "DFFlagDebugPauseVoxelizer", true,
                "DFFlagDebugSkipMeshVoxelizer", true,
                "FIntFRMMaxGrassDistance", 0,
                "FIntFRMMinGrassDistance", 0,
                "FIntGrassMovementReducedMotionFactor", 0,
                "FIntDebugForceMSAASamples", 0,
                "DFFlagTextureQualityOverrideEnabled", true,
                "DFIntTextureQualityOverride", 1,
                "DFIntCSGLevelOfDetailSwitchingDistance", 100,
                "DFIntCSGLevelOfDetailSwitchingDistanceL12", 75,
                "DFIntCSGLevelOfDetailSwitchingDistanceL23", 100,
                "DFIntCSGLevelOfDetailSwitchingDistanceL34", 150,
                "DFIntDebugFRMQualityLevelOverride", 1
        );
    }

    private String presetPing() {
        return jsonOf(
                "DFIntRakNetMtuValue1InBytes", 1200,
                "DFIntInterpolationFrameVelocityThresholdMillionth", 1,
                "DFIntS2PhysicsSenderRate", 60,
                "DFIntPhysicsSenderMaxBandwidthBps", 75000,
                "FIntMaxTimestepMultiplierAcceleration", 7
        );
    }

    private String presetLowEnd() {
        return jsonOf(
                "DFIntTaskSchedulerTargetFps", 60,
                "FFlagEnableAndroidVsync", false,
                "FFlagTaskSchedulerLimitTargetFpsTo2402", false,
                "FFlagTaskSchedulerLimitTargetFpsTo3000", false,
                "FFlagGameBasicSettingsFramerateCap5", false,
                "DFIntGraphicsQualityMaxFpsTarget", 0,
                "FFlagDisablePostFx", true,
                "FIntRenderShadowIntensity", 0,
                "FFlagDebugForceDisableShadows", true,
                "FFlagDisableLightingGlobalShadows", true,
                "FFlagRenderInitShadowmaps", false,
                "DFFlagDebugPauseVoxelizer", true,
                "DFFlagDebugSkipMeshVoxelizer", true,
                "FIntFRMMaxGrassDistance", 0,
                "FIntFRMMinGrassDistance", 0,
                "FIntGrassMovementReducedMotionFactor", 0,
                "FIntDebugForceMSAASamples", 0,
                "DFFlagTextureQualityOverrideEnabled", true,
                "DFIntTextureQualityOverride", 0,
                "DFIntCSGLevelOfDetailSwitchingDistance", 0,
                "DFIntCSGLevelOfDetailSwitchingDistanceL12", 0,
                "DFIntCSGLevelOfDetailSwitchingDistanceL23", 0,
                "DFIntCSGLevelOfDetailSwitchingDistanceL34", 0,
                "DFIntDebugFRMQualityLevelOverride", 1
        );
    }

    private String presetCompleto() {
        return merge(presetFps(), presetPing());
    }

    private String presetFullPotencia() {
        return jsonOf(
                // FPS / scheduler
                "DFIntTaskSchedulerTargetFps", 240,
                "FFlagTaskSchedulerLimitTargetFpsTo2402", false,
                "FFlagTaskSchedulerLimitTargetFpsTo3000", false,
                "FFlagGameBasicSettingsFramerateCap5", false,
                "DFIntGraphicsQualityMaxFpsTarget", 0,
                "FFlagEnableAndroidVsync", false,
                "DFFlagReduceCPUWhenBG", true,
                // Performance sem travar a qualidade gráfica
                "FFlagFixGraphicsQuality", true,
                "FFlagCommitToGraphicsQualityFix", true,
                "FFlagFastGPULightCulling3", true,
                "FFlagPreloadAllFonts", true,
                "DFFlagDebugPauseVoxelizer", true,
                "DFFlagDebugSkipMeshVoxelizer", true,
                // Paralelismo / replicação / compressão
                "FIntSimWorldTaskQueueParallelTasks", 12,
                "FIntSmoothClusterTaskQueueMaxParallelTasks", 12,
                "DFIntMegaReplicatorNumParallelTasks", 6,
                "DFIntReplicationDataCacheNumParallelTasks", 6,
                "DFIntInterpolationNumParallelTasks", 6,
                "DFIntMegaReplicatorNetworkQualityProcessorUnit", 10,
                "DFIntBufferCompressionLevel", 0,
                "DFIntClusterCompressionLevel", 0,
                "DFIntJoinDataCompressionLevel", 0,
                "DFFlagNetworkSchemaImprovements", true,
                "DFFlagGameNetFixReplicationSkipBug", true,
                "DFFlagClampIncomingReplicationLag", true,
                "DFIntIncomingReplicationLagBudgetMs", 0,
                "DFIntReplicationSmoothingWindowMs", 0,
                "DFIntInputReplicationDelay", 0,
                "DFIntInputLagReduction", 1,
                "DFIntLatencyBufferSize", 32,
                "DFIntClientPacketMaxDelayMs", 1,
                "DFIntClientPacketMaxFrameMicroseconds", 500,
                "DFIntClientPacketHealthyAllocationPercent", 20,
                "DFIntClientPacketExcessMicroseconds", 1000,
                "DFIntClientTickRate", 300,
                "DFIntServerTickRate", 60,
                "DFIntServerPhysicsUpdateRate", 60,
                // Envio de física / banda
                "DFIntS2PhysicsSenderRate", 100,
                "DFIntPhysicsSenderMaxBandwidthBps", 150000,
                "DFFlagPhysicsSenderUseAdaptiveBandwidth", true,
                "DFIntDataSenderMaxBandwidthBps", 1000000,
                "DFIntDataSenderMaxJoinBandwidthBps", 1000000,
                "DFIntDataSenderRate", 20000,
                "DFIntCodecMaxOutgoingFrames", 10000,
                "DFIntCodecMaxIncomingPackets", 100,
                "DFIntWaitOnRecvFromLoopEndedMS", 10,
                "DFIntWaitOnUpdateNetworkLoopEndedMS", 100,
                // RakNet / MTU / retransmissão
                "DFIntConnectionMTUSize", 1200,
                "DFIntRakNetMtuValue1InBytes", 1280,
                "DFIntRakNetMtuValue2InBytes", 1240,
                "DFIntRakNetMtuValue3InBytes", 1200,
                "DFIntRakNetLoopMs", 1,
                "DFIntRakNetNakResendDelayMs", 10,
                "DFIntRakNetNakResendDelayMsMax", 100,
                "DFIntRakNetNakResendDelayRttPercent", 50,
                "DFIntRakNetResendRttMultiple", 1,
                "FIntRakNetResendBufferArrayLength", 128,
                "DFIntRaknetBandwidthPingSendEveryXSeconds", 1,
                "DFIntOptimizePingThreshold", 50,
                "FFlagOptimizeNetwork", true,
                "FFlagOptimizeNetworkRouting", true,
                "FFlagOptimizeNetworkTransport", true,
                "FFlagOptimizeServerTickRate", true,
                "DFIntPlayerNetworkUpdateQueueSize", 20,
                "DFIntPlayerNetworkUpdateRate", 60,
                "DFIntNetworkPrediction", 120,
                "DFIntNetworkLatencyTolerance", 1,
                // Interpolação / timestep
                "DFIntInterpolationFramePositionThresholdMillionth", 1,
                "DFIntInterpolationFrameRotVelocityThresholdMillionth", 1,
                "DFIntInterpolationFrameVelocityThresholdMillionth", 1,
                "DFIntInterpolationNumMechanismsPerTask", 1,
                "DFIntInterpolationNumMechanismsBatchSize", 1,
                "DFIntInterpolationMinAssemblyCount", 1,
                "DFIntMaxInterpolationRecursionsBeforeCheck", 1,
                "FIntInterpolationMaxDelayMSec", 75,
                "FIntInterpolationAwareTargetTimeLerpHundredth", 100,
                "DFIntNumFramesAllowedToBeAboveError", 1,
                "DFIntNumFramesToKeepAfterInterpolation", 1,
                "FIntMaxTimestepMultiplierAcceleration", 7
        );
    }

    // =========================
    // Shizuku / shell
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

    private boolean hasShizukuPermission() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Exception e) {
            return false;
        }
    }

    private void connectShizukuOrRefresh() {
        try {
            if (!Shizuku.pingBinder()) {
                toast("Abra o Shizuku e toque em Iniciar.");
                refreshRobloxAndRoot();
            } else if (!hasShizukuPermission()) {
                Shizuku.requestPermission(100);
            } else {
                refreshRobloxAndRoot();
            }
        } catch (Exception e) {
            toast("Não foi possível conectar ao Shizuku.");
        }
    }

    /**
     * Cria um processo shell pelo Shizuku. O aplicativo não chama su e não
     * precisa ter root próprio; a autorização vem do serviço Shizuku.
     */
    private Process newShizukuProcess(String cmd) throws Exception {
        if (!Shizuku.pingBinder()) {
            throw new IllegalStateException("Shizuku não está executando");
        }
        if (!hasShizukuPermission()) {
            throw new SecurityException("Permissão do Shizuku não concedida");
        }
        Method method = Shizuku.class.getDeclaredMethod(
                "newProcess", String[].class, String[].class, String.class);
        method.setAccessible(true);
        Object[] args = new Object[]{
                new String[]{"sh", "-c", cmd},
                null,
                null
        };
        return (Process) method.invoke(null, args);
    }

    private String runSu(String cmd) {
        try {
            Process p = newShizukuProcess(cmd);
            String out = readStream(p.getInputStream());
            String err = readStream(p.getErrorStream());
            p.waitFor();
            String all = (out + "\n" + err).trim();
            return all;
        } catch (Exception e) {
            return "ERRO: " + e;
        }
    }

    private String runSuWithInput(String cmd, String input) {
        try {
            Process p = newShizukuProcess(cmd);
            OutputStream os = p.getOutputStream();
            os.write(input.getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();
            String out = readStream(p.getInputStream());
            String err = readStream(p.getErrorStream());
            p.waitFor();
            return (out + "\n" + err).trim();
        } catch (Exception e) {
            return "ERRO: " + e;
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
            boolean ready = hasShizukuPermission();
            List<String> pkgs = detectPackages();
            String procs = runSu("ps -A 2>/dev/null | grep -i roblox");

            runOnUiThread(() -> {
                shizukuOk = ready;
                shizukuChecked = true;
                robloxPkgs.clear();
                robloxPkgs.addAll(pkgs);
                pkgAdapter.notifyDataSetChanged();
                int idx = robloxPkgs.indexOf(DEFAULT_PKG);
                if (idx >= 0) pkgSpinner.setSelection(idx);

                String pkgText = String.join(", ", pkgs);
                String uid = id.contains("uid=") ? id : "sem resposta";
                status.setText("Shizuku: " + (ready ? "OK (" + uid + ")" : "não conectado")
                        + "\nRoblox: " + pkgText);
                status.setTextColor(ready ? TEXT_SOFT : DANGER);
                updateDockStatus();

                appendLog("=== Detecção ===\n");
                appendLog("Shizuku: " + (ready ? "conectado" : "indisponível") + "\n");
                appendLog("id remoto: " + id + "\n");
                appendLog("pacotes: " + pkgText + "\n");
                appendLog("processos:\n" + (procs.isEmpty() ? "(nenhum)" : procs) + "\n\n");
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
            toast("JSON inválido: " + e.getMessage());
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
                appendLog("=== Aplicar ===\n");
                appendLog("pacote: " + pkg + "\n");
                appendLog(sb.toString());
                appendLog("prop agora: " + propNow.trim() + "\n");
                appendLog("arquivo agora:\n" + verify + "\n\n");
                toast("Flags aplicadas. Roblox fechado.");
            });
        }).start();
    }

    private void readFlags() {
        new Thread(() -> {
            String out = runSu("cat " + FLAGS_PATH + " 2>/dev/null");
            String prop = runSu("getprop " + FPS_PROP);
            String procs = runSu("ps -A 2>/dev/null | grep -i roblox");

            runOnUiThread(() -> {
                if (!out.isEmpty() && !out.startsWith("ERRO")) {
                    String pretty;
                    try {
                        pretty = new JSONObject(out).toString(2);
                    } catch (Exception e) {
                        pretty = out;
                    }
                    settingText = true;
                    editor.setText(pretty);
                    settingText = false;
                    presetSpinner.setSelection(0);
                }
                appendLog("=== Ler flags ===\n");
                appendLog("arquivo:\n" + (out.isEmpty() ? "(vazio/inexistente)" : out) + "\n");
                appendLog("prop: " + prop.trim() + "\n");
                appendLog("processos:\n" + (procs.isEmpty() ? "(nenhum)" : procs) + "\n\n");
            });
        }).start();
    }

    private void backupFlags() {
        new Thread(() -> {
            String out = runSu("if [ -f " + FLAGS_PATH + " ]; then cp -f " + FLAGS_PATH
                    + " " + BACKUP_PATH + " && echo backup_ok; else echo sem_arquivo; fi");
            runOnUiThread(() -> {
                appendLog("=== Backup ===\n" + out + "\n\n");
                toast(out.contains("backup_ok") ? "Backup salvo." : "Nada para backup.");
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
                appendLog("=== Restaurar ===\n" + out + "\n\n");
                if (out.contains("restore_ok")) {
                    readFlags();
                    toast("Backup restaurado. Roblox fechado.");
                } else {
                    toast("Nenhum backup encontrado.");
                }
            });
        }).start();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this, R.style.PurpleDialog)
                .setTitle("Limpar flags?")
                .setMessage("Remove " + FLAGS_PATH + ", desativa a prop de FPS e fecha o Roblox.")
                .setPositiveButton("Limpar", (dialog, which) -> clearFlags())
                .setNegativeButton("Cancelar", null)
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
                presetSpinner.setSelection(0);
                appendLog("=== Limpar ===\n" + out + "\n\n");
                toast("Flags removidas. Roblox fechado.");
            });
        }).start();
    }

    private void copyJson() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText("fflags", editor.getText().toString()));
        toast("JSON copiado.");
    }

    private void pasteJson() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            toast("Clipboard vazio.");
            return;
        }
        CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (text == null) {
            toast("Clipboard vazio.");
            return;
        }
        settingText = true;
        editor.setText(text.toString());
        settingText = false;
        presetSpinner.setSelection(0);
        toast("JSON colado.");
    }

    private void toast(final String msg) {
        runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pkgAdapter != null) {
            refreshRobloxAndRoot();
        }
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener);
        Shizuku.removeBinderReceivedListener(shizukuBinderReceived);
        Shizuku.removeBinderDeadListener(shizukuBinderDead);
        super.onDestroy();
    }

    /**
     * EditText que permite tocar para editar, mas quando o dedo arrasta na vertical
     * rola a tela inteira (ScrollView pai) em vez de selecionar texto.
     */
    private static class DragScrollEditText extends EditText {
        private final ScrollView target;
        private final int touchSlop;
        private float downY;
        private float lastY;
        private boolean dragging;

        DragScrollEditText(Context context, ScrollView target) {
            super(context);
            this.target = target;
            this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY = event.getY();
                    lastY = downY;
                    dragging = false;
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
                            target.scrollBy(0, delta);
                            lastY = y;
                        }
                        return true;
                    }
                    return super.onTouchEvent(event);

                case MotionEvent.ACTION_UP:
                    if (dragging) {
                        dragging = false;
                        return true;
                    }
                    return super.onTouchEvent(event);

                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    return super.onTouchEvent(event);

                default:
                    return super.onTouchEvent(event);
            }
        }
    }
}
