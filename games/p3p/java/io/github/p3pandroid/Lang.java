package io.github.p3pandroid;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The launcher's texts in the device's language. Callers keep their Spanish and English pair (t(es, en)); the other
 * languages are looked up here by the English text, which falls back to English when a text has no translation.
 * Texts with a variable part take it through String.format (%s, %d), so the key stays the same.
 * Only the launcher: the game picks its own text language (the "language" key of config.txt, or the device's).
 */
final class Lang {
    // The columns of the table, after the English key.
    private static final String[] COLUMNS = {"fr", "de", "it", "pt", "ja", "ko", "zh-Hans", "zh-Hant"};
    private static final Map<String, String[]> TABLE = new HashMap<>();
    private static final String DEVICE = device();

    private Lang() {}

    /** The device's language as one of es, en and the table's columns (anything else: en). */
    static String device() {
        Locale l = Locale.getDefault();
        String lang = l.getLanguage();
        if (lang.equals("zh")) {
            String script = l.getScript(), country = l.getCountry();
            boolean traditional = script.equals("Hant")
                    || (script.isEmpty() && (country.equals("TW") || country.equals("HK") || country.equals("MO")));
            return traditional ? "zh-Hant" : "zh-Hans";
        }
        if (lang.equals("es") || lang.equals("en")) return lang;
        for (String c : COLUMNS)
            if (c.equals(lang)) return c;
        return "en";
    }

    /** The device's language as Steam calls it. */
    static String steam() {
        switch (DEVICE) {
            case "es": return "spanish";
            case "fr": return "french";
            case "de": return "german";
            case "it": return "italian";
            case "pt": return "brazilian";
            case "ja": return "japanese";
            case "ko": return "koreana";
            case "zh-Hans": return "schinese";
            case "zh-Hant": return "tchinese";
            default: return "english";
        }
    }

    static String t(String spanish, String english) {
        if (DEVICE.equals("es")) return spanish;
        if (DEVICE.equals("en")) return english;
        String[] row = TABLE.get(english);
        if (row == null) return english;
        for (int k = 0; k < COLUMNS.length; k++)
            if (COLUMNS[k].equals(DEVICE)) return row[k];
        return english;
    }

    static String f(String spanish, String english, Object... args) {
        return String.format(Locale.getDefault(), t(spanish, english), args);
    }

    private static void put(String english, String... others) {
        if (others.length != COLUMNS.length) throw new IllegalArgumentException(english);
        TABLE.put(english, others);
    }

    static {
        put("Quick menu", "Menu rapide", "Schnellmenü", "Menu rapido", "Menu rápido", "クイックメニュー", "빠른 메뉴", "快捷菜单", "快速選單");
        put("Quick settings while playing", "Réglages rapides pendant le jeu", "Schnelleinstellungen während des Spiels", "Impostazioni rapide durante il gioco", "Ajustes rápidos durante a partida", "プレイ中のクイック設定", "플레이 중 빠른 설정", "游戏中的快捷设置", "遊戲中的快速設定");
        put("Stretch screen", "Étirer l'écran", "Bildschirm strecken", "Allunga schermo", "Esticar tela", "画面を引き伸ばす", "화면 늘리기", "拉伸屏幕", "拉伸畫面");
        put("Fills the screen; may distort the image.", "Remplit l'écran ; l'image peut être déformée.", "Füllt den Bildschirm; das Bild kann verzerrt werden.", "Riempie lo schermo; l'immagine potrebbe deformarsi.", "Preenche a tela; pode distorcer a imagem.", "画面全体に表示します。映像が歪む場合があります。", "화면을 채우며 이미지가 왜곡될 수 있습니다.", "填满屏幕；图像可能变形。", "填滿螢幕；影像可能變形。");
        put("On-screen controls", "Commandes à l'écran", "Bildschirmsteuerung", "Controlli su schermo", "Controles na tela", "画面上の操作", "화면 컨트롤", "屏幕控制", "螢幕控制");
        put("Show or hide the virtual buttons.", "Afficher ou masquer les boutons virtuels.", "Virtuelle Tasten ein- oder ausblenden.", "Mostra o nasconde i pulsanti virtuali.", "Mostrar ou ocultar os botões virtuais.", "仮想ボタンを表示または非表示にします。", "가상 버튼 표시 또는 숨기기", "显示或隐藏虚拟按键。", "顯示或隱藏虛擬按鍵。");
        put("Control opacity", "Opacité des commandes", "Transparenz der Steuerung", "Opacità dei controlli", "Opacidade dos controles", "操作ボタンの不透明度", "컨트롤 불투명도", "控制透明度", "控制透明度");
        put("Change applies immediately.", "Le changement s'applique immédiatement.", "Die Änderung wird sofort übernommen.", "La modifica viene applicata subito.", "Ajuste aplicado imediatamente.", "変更はすぐに反映されます。", "변경 사항이 즉시 적용됩니다.", "更改会立即生效。", "變更會立即生效。");
        put("Other options stay in the Launcher because they must be set before the game starts.", "Les autres options restent dans le Launcher, car elles doivent être définies avant le démarrage du jeu.", "Andere Optionen bleiben im Launcher, da sie vor dem Spielstart festgelegt werden müssen.", "Le altre opzioni restano nel Launcher perché vanno impostate prima di avviare il gioco.", "As demais opções ficam no Launcher porque precisam ser definidas antes de iniciar o jogo.", "その他の設定はゲーム開始前に設定する必要があるため、ランチャーに残ります。", "다른 옵션은 게임 시작 전에 설정해야 하므로 런처에 유지됩니다.", "其他选项需要在游戏启动前设置，因此保留在启动器中。", "其他選項需要在遊戲啟動前設定，因此保留在啟動器中。");
        put("Exit game", "Quitter le jeu", "Spiel beenden", "Esci dal gioco", "Sair do jogo", "ゲームを終了", "게임 종료", "退出游戏", "結束遊戲");
        put("Resume game", "Reprendre le jeu", "Spiel fortsetzen", "Riprendi il gioco", "Continuar jogando", "ゲームに戻る", "게임 계속하기", "继续游戏", "繼續遊戲");
        put("Exit game?", "Quitter le jeu ?", "Spiel beenden?", "Uscire dal gioco?", "Sair do jogo?", "ゲームを終了しますか？", "게임을 종료할까요?", "退出游戏？", "結束遊戲？");
        put("You will return to the Launcher.", "Vous retournerez au Launcher.", "Du kehrst zum Launcher zurück.", "Tornerai al Launcher.", "Você voltará para o Launcher.", "ランチャーに戻ります。", "런처로 돌아갑니다.", "你将返回启动器。", "你將返回啟動器。");
        put("Keep playing", "Continuer à jouer", "Weiterspielen", "Continua a giocare", "Continuar", "プレイを続ける", "계속 플레이", "继续游戏", "繼續遊戲");
        // Options
        // Added with the 0.3.0 options screen and the texts that were missing
        put("Tools", "Outils", "Werkzeuge", "Strumenti", "Ferramentas", "ツール", "도구", "工具", "工具");
        put("720p (recommended)",
                "720p (recommandée)",
                "720p (empfohlen)",
                "720p (consigliata)",
                "720p (recomendada)",
                "720p（推奨）",
                "720p (권장)",
                "720p（推荐）",
                "720p（建議）");
        put("1080p (heavy)",
                "1080p (lourde)",
                "1080p (rechenintensiv)",
                "1080p (pesante)",
                "1080p (pesada)",
                "1080p（高負荷）",
                "1080p (무거움)",
                "1080p（负载高）",
                "1080p（負載高）");
        put("720p is the handheld console's resolution and the one that runs best; 1080p needs a powerful phone.",
                "720p est la résolution de la console portable et celle qui tourne le mieux ; 1080p demande un téléphone puissant.",
                "720p ist die Auflösung der Handheld-Konsole und läuft am besten; 1080p braucht ein leistungsstarkes Handy.",
                "720p è la risoluzione della console portatile e quella che funziona meglio; 1080p richiede un telefono potente.",
                "720p é a resolução do console portátil e a que roda melhor; 1080p exige um celular potente.",
                "720pは携帯モードの解像度で、最も快適に動作します。1080pは高性能なスマートフォンが必要です。",
                "720p는 휴대 모드 해상도이며 가장 잘 동작합니다. 1080p는 고성능 휴대폰이 필요합니다.",
                "720p 是掌机模式的分辨率，运行最流畅；1080p 需要高性能手机。",
                "720p 是掌機模式的解析度，執行最流暢；1080p 需要高效能手機。");
        put("Sharp upscaling (FSR)",
                "Mise à l'échelle nette (FSR)",
                "Scharfe Hochskalierung (FSR)",
                "Upscaling nitido (FSR)",
                "Ampliação nítida (FSR)",
                "シャープなアップスケール（FSR）",
                "선명한 업스케일링 (FSR)",
                "锐利放大（FSR）",
                "銳利放大（FSR）");
        put("Performance",
                "Performances",
                "Leistung",
                "Prestazioni",
                "Desempenho",
                "パフォーマンス",
                "성능",
                "性能",
                "效能");
        put("On modest phones 30 fps is usually smoother than 60. \"Prefer the fast ones\" helps when the GPU is not at its limit.",
                "Sur les téléphones modestes, 30 fps est souvent plus fluide que 60. \"Privilégier les rapides\" aide quand le GPU n'est pas à sa limite.",
                "Auf einfachen Handys läuft 30 fps meist flüssiger als 60. \"Schnelle bevorzugen\" hilft, wenn die GPU nicht am Limit ist.",
                "Sui telefoni modesti 30 fps è di solito più fluido di 60. \"Preferisci i veloci\" aiuta quando la GPU non è al limite.",
                "Em celulares modestos, 30 fps costuma ser mais fluido que 60. \"Priorizar os rápidos\" ajuda quando a GPU não está no limite.",
                "性能の低いスマートフォンでは、60fpsより30fpsの方が滑らかなことが多いです。GPUが限界に達していない場合は「高速コアを優先」が有効です。",
                "성능이 낮은 휴대폰에서는 60fps보다 30fps가 더 부드러운 경우가 많습니다. GPU가 한계에 도달하지 않았다면 \"빠른 코어 우선\"이 도움이 됩니다.",
                "在性能较低的手机上，30 fps 通常比 60 fps 更流畅。当 GPU 未达到极限时，“优先使用高速核心”会有帮助。",
                "在效能較低的手機上，30 fps 通常比 60 fps 更流暢。當 GPU 未達極限時，「優先使用高速核心」會有幫助。");
        put("CPU cores",
                "Cœurs du processeur",
                "CPU-Kerne",
                "Core della CPU",
                "Núcleos da CPU",
                "CPUコア",
                "CPU 코어",
                "CPU 核心",
                "CPU 核心");
        put("Automatic",
                "Automatique",
                "Automatisch",
                "Automatico",
                "Automático",
                "自動",
                "자동",
                "自动",
                "自動");
        put("Prefer the fast ones",
                "Privilégier les rapides",
                "Schnelle bevorzugen",
                "Preferisci i veloci",
                "Priorizar os rápidos",
                "高速コアを優先",
                "빠른 코어 우선",
                "优先使用高速核心",
                "優先使用高速核心");
        put("Audio",
                "Audio",
                "Audio",
                "Audio",
                "Áudio",
                "オーディオ",
                "오디오",
                "音频",
                "音訊");
        put("Audio output",
                "Sortie audio",
                "Audioausgabe",
                "Uscita audio",
                "Saída de áudio",
                "オーディオ出力",
                "오디오 출력",
                "音频输出",
                "音訊輸出");
        put("Low latency",
                "Faible latence",
                "Niedrige Latenz",
                "Bassa latenza",
                "Baixa latência",
                "低遅延",
                "저지연",
                "低延迟",
                "低延遲");
        put("Normal (more stable)",
                "Normal (plus stable)",
                "Normal (stabiler)",
                "Normale (più stabile)",
                "Normal (mais estável)",
                "標準（より安定）",
                "일반 (더 안정적)",
                "标准（更稳定）",
                "標準（更穩定）");
        put("If the sound breaks up with headphones, try \"Normal\".",
                "Si le son saccade avec un casque, essayez \"Normal\".",
                "Wenn der Ton mit Kopfhörern aussetzt, probiere \"Normal\".",
                "Se l'audio si interrompe con le cuffie, prova \"Normale\".",
                "Se o som falhar com fone de ouvido, tente \"Normal\".",
                "ヘッドホンで音が途切れる場合は「標準」を試してください。",
                "헤드폰에서 소리가 끊기면 \"일반\"을 사용해 보세요.",
                "如果耳机出现声音断续，请尝试“标准”。",
                "如果耳機出現聲音斷續，請嘗試「標準」。");
        put("Mods",
                "Mods",
                "Mods",
                "Mod",
                "Mods",
                "Mod",
                "모드",
                "模组",
                "模組");
        put("Mod manager",
                "Gestionnaire de mods",
                "Mod-Manager",
                "Gestione mod",
                "Gerenciador de mods",
                "Modマネージャー",
                "모드 관리자",
                "模组管理器",
                "模組管理器");
        put("Open",
                "Ouvrir",
                "Öffnen",
                "Apri",
                "Abrir",
                "開く",
                "열기",
                "打开",
                "開啟");
        put("Device diagnostics",
                "Diagnostic de l'appareil",
                "Gerätediagnose",
                "Diagnostica del dispositivo",
                "Diagnóstico do dispositivo",
                "端末の診断",
                "기기 진단",
                "设备诊断",
                "裝置診斷");
        put("Game: %s. Prepare the local shader cache to continue.",
                "Jeu : %s. Préparez le cache de shaders local pour continuer.",
                "Spiel: %s. Bereite den lokalen Shader-Cache vor, um fortzufahren.",
                "Gioco: %s. Prepara la cache degli shader locale per continuare.",
                "Jogo: %s. Prepare o cache de shaders local para continuar.",
                "ゲーム：%s。続行するにはローカルのシェーダーキャッシュを準備してください。",
                "게임: %s. 계속하려면 로컬 셰이더 캐시를 준비하세요.",
                "游戏：%s。请先准备本地着色器缓存以继续。",
                "遊戲：%s。請先準備本機著色器快取以繼續。");
        put("Scanning game modules (%d of %d)…",
                "Analyse des modules du jeu (%d sur %d)…",
                "Spielmodule werden durchsucht (%d von %d)…",
                "Scansione dei moduli del gioco (%d di %d)…",
                "Analisando módulos do jogo (%d de %d)…",
                "ゲームモジュールをスキャン中（%d / %d）…",
                "게임 모듈 검사 중 (%d/%d)…",
                "正在扫描游戏模块（%d / %d）…",
                "正在掃描遊戲模組（%d / %d）…");
        put("Generating local shaders (module %d of %d)…",
                "Génération des shaders locaux (module %d sur %d)…",
                "Lokale Shader werden erzeugt (Modul %d von %d)…",
                "Generazione degli shader locali (modulo %d di %d)…",
                "Gerando shaders locais (módulo %d de %d)…",
                "ローカルシェーダーを生成中（モジュール %d / %d）…",
                "로컬 셰이더 생성 중 (모듈 %d/%d)…",
                "正在生成本地着色器（模块 %d / %d）…",
                "正在產生本機著色器（模組 %d / %d）…");
        put("Keep the app open during preparation. Additional shaders are generated on first use and may briefly pause gameplay.",
                "Gardez l'application ouverte pendant la préparation. Des shaders supplémentaires sont générés à la première utilisation et peuvent brièvement interrompre le jeu.",
                "Lass die App während der Vorbereitung geöffnet. Weitere Shader werden bei der ersten Verwendung erzeugt und können das Spiel kurz anhalten.",
                "Tieni l'app aperta durante la preparazione. Altri shader vengono generati al primo utilizzo e possono mettere brevemente in pausa il gioco.",
                "Mantenha o app aberto durante a preparação. Shaders adicionais são gerados no primeiro uso e podem pausar o jogo por instantes.",
                "準備中はアプリを開いたままにしてください。追加のシェーダーは初回使用時に生成され、ゲームが一瞬止まることがあります。",
                "준비하는 동안 앱을 열어 두세요. 추가 셰이더는 처음 사용할 때 생성되며 게임이 잠시 멈출 수 있습니다.",
                "准备期间请保持应用打开。额外的着色器会在首次使用时生成，可能会让游戏短暂停顿。",
                "準備期間請保持應用程式開啟。額外的著色器會在首次使用時產生，可能讓遊戲短暫停頓。");
        put("Stick",
                "Stick",
                "Stick",
                "Stick",
                "Analógico",
                "スティック",
                "스틱",
                "摇杆",
                "搖桿");
        put("Game files", "Fichiers du jeu", "Spieldateien", "File del gioco", "Arquivos do jogo", "ゲームファイル", "게임 파일",
                "游戏文件", "遊戲檔案");
        put("Language", "Langue", "Sprache", "Lingua", "Idioma", "言語", "언어", "语言", "語言");
        put("Display", "Affichage", "Anzeige", "Schermo", "Imagem", "表示", "화면", "显示", "顯示");
        put("Controls", "Commandes", "Steuerung", "Controlli", "Controles", "操作", "조작", "控制", "控制");
        put("Text and subtitle language", "Langue des textes et sous-titres", "Sprache für Texte und Untertitel",
                "Lingua di testi e sottotitoli", "Idioma dos textos e legendas", "テキストと字幕の言語", "텍스트 및 자막 언어",
                "文本和字幕语言", "文字與字幕語言");
        put("Automatic (device language)", "Automatique (langue de l'appareil)", "Automatisch (Gerätesprache)",
                "Automatica (lingua del dispositivo)", "Automático (idioma do dispositivo)", "自動（端末の言語）",
                "자동 (기기 언어)", "自动（设备语言）", "自動（裝置語言）");
        put("Resolution", "Résolution", "Auflösung", "Risoluzione", "Resolução", "解像度", "해상도", "分辨率", "解析度");
        put("Interface", "Interface", "Benutzeroberfläche", "Interfaccia", "Interface", "インターフェース", "인터페이스",
                "界面", "介面");
        put("720p (faster)", "720p (plus rapide)", "720p (schneller)", "720p (più veloce)", "720p (mais rápida)",
                "720p（高速）", "720p (더 빠름)", "720p（更快）", "720p（較快）");
        put("1080p (sharp text)", "1080p (texte net)", "1080p (scharfer Text)", "1080p (testo nitido)",
                "1080p (texto nítido)", "1080p（くっきりした文字）", "1080p (선명한 텍스트)", "1080p（文字清晰）",
                "1080p（文字清晰）");
        put("Graphics", "Graphismes", "Grafik", "Grafica", "Gráficos", "グラフィック", "그래픽", "画质", "畫質");
        put("Low", "Bas", "Niedrig", "Bassa", "Baixo", "低", "낮음", "低", "低");
        put("Medium", "Moyens", "Mittel", "Media", "Médio", "中", "중간", "中", "中");
        put("High", "Élevés", "Hoch", "Alta", "Alto", "高", "높음", "高", "高");
        put("Frame rate", "Images par seconde", "Bildrate", "Fotogrammi al secondo", "Quadros por segundo",
                "フレームレート", "프레임 레이트", "帧率", "影格率");
        put("Shadows", "Ombres", "Schatten", "Ombre", "Sombras", "影", "그림자", "阴影", "陰影");
        put("Off", "Désactivé", "Aus", "Disattivato", "Desativado", "オフ", "끔", "关", "關");
        put("Fullscreen (stretch)", "Plein écran (étirer)", "Vollbild (strecken)", "Schermo intero (allarga)", "Tela cheia (esticar)", "\u5168\u753b\u9762\uff08\u5f15\u304d\u4f38\u3070\u3057\uff09", "\uc804\uccb4 \ud654\uba74 (\ub298\uc774\uae30)", "\u5168\u5c4f\uff08\u62c9\u4f38\uff09", "\u5168\u87a2\u5e55\uff08\u62c9\u4f38\uff09");
        put("On", "Activé", "An", "Attivato", "Ativado", "オン", "켬", "开", "開");
        put("FPS counter", "Compteur de FPS", "FPS-Anzeige", "Contatore FPS", "Contador de FPS", "FPS表示", "FPS 표시",
                "帧率显示", "FPS 顯示");
        put("On-screen controls", "Commandes tactiles", "Touch-Steuerung", "Comandi touch", "Controles na tela",
                "タッチ操作", "터치 컨트롤", "触屏按键", "觸控按鍵");
        put("Button size", "Taille des boutons", "Tastengröße", "Dimensione dei pulsanti", "Tamanho dos botões",
                "ボタンの大きさ", "버튼 크기", "按键大小", "按鍵大小");
        put("Small", "Petite", "Klein", "Piccola", "Pequeno", "小", "작게", "小", "小");
        put("Normal", "Normale", "Normal", "Normale", "Normal", "標準", "보통", "标准", "標準");
        put("Large", "Grande", "Groß", "Grande", "Grande", "大", "크게", "大", "大");
        put("Button opacity", "Opacité des boutons", "Deckkraft der Tasten", "Opacità dei pulsanti",
                "Opacidade dos botões", "ボタンの不透明度", "버튼 불투명도", "按键不透明度", "按鍵不透明度");
        put("Button layout style", "Disposition des boutons", "Tastenanordnung", "Disposizione dei pulsanti",
                "Estilo dos botões", "ボタン配置", "버튼 배치", "按键布局", "按鍵配置");
        put("Nintendo Switch", "Nintendo Switch", "Nintendo Switch", "Nintendo Switch", "Nintendo Switch",
                "Nintendo Switch", "Nintendo Switch", "Nintendo Switch", "Nintendo Switch");
        put("Xbox", "Xbox", "Xbox", "Xbox", "Xbox", "Xbox", "Xbox", "Xbox", "Xbox");
        put("Use Nintendo button positions and labels.", "Utiliser la disposition et les symboles Nintendo.",
                "Nintendo-Tastenanordnung und -Beschriftung verwenden.", "Usa la disposizione e le etichette Nintendo.",
                "Usa o posicionamento e os símbolos Nintendo.", "Nintendo 配置とボタン表記を使用します。",
                "Nintendo 버튼 배치와 표기를 사용합니다.", "使用 Nintendo 按键布局和标记。", "使用 Nintendo 按鍵配置和標記。");
        put("Controller", "Manette", "Controller", "Controller", "Controle", "コントローラー", "컨트롤러", "手柄", "手把");
        put("Controller mapping", "Configuration de la manette", "Controller-Belegung", "Mappatura del controller", "Mapeamento do controle", "コントローラーの割り当て", "컨트롤러 매핑", "手柄按键映射", "手把按鍵對應");
        put("Connected controllers", "Manettes connectées", "Verbundene Controller", "Controller collegati", "Controles conectados", "接続中のコントローラー", "연결된 컨트롤러", "已连接的手柄", "已連接的手把");
        put("Live test", "Test en direct", "Live-Test", "Test in tempo reale", "Teste ao vivo", "ライブテスト", "실시간 테스트", "实时测试", "即時測試");
        put("Press a button or move a stick on your controller to see what it does.", "Appuyez sur un bouton ou bougez un stick pour voir ce qu'il fait.", "Drücke eine Taste oder bewege einen Stick, um zu sehen, was passiert.", "Premi un tasto o muovi uno stick per vedere cosa fa.", "Aperte um botão ou mova um analógico do controle para ver o que ele faz.", "ボタンを押すかスティックを動かすと、その動作が表示されます。", "버튼을 누르거나 스틱을 움직이면 동작을 볼 수 있습니다.", "按下按键或推动摇杆，即可查看其作用。", "按下按鍵或推動搖桿，即可查看其作用。");
        put("Buttons", "Boutons", "Tasten", "Tasti", "Botões", "ボタン", "버튼", "按键", "按鍵");
        put("Tap Set, then press the button you want on your controller. Whatever you leave alone keeps working as before. Changes are saved automatically.", "Touchez Assigner, puis appuyez sur le bouton voulu de la manette. Ce que vous ne touchez pas fonctionne comme avant. Les changements sont enregistrés automatiquement.", "Tippe auf Zuweisen und drücke dann die gewünschte Taste am Controller. Was du nicht änderst, funktioniert wie bisher. Änderungen werden automatisch gespeichert.", "Tocca Assegna, poi premi il tasto desiderato sul controller. Quello che non tocchi continua a funzionare come prima. Le modifiche vengono salvate automaticamente.", "Toque em Definir e aperte o botão desejado no controle. O que você não mexer continua funcionando como antes. As alterações são salvas automaticamente.", "「設定」をタップし、コントローラーで割り当てたいボタンを押してください。変更しない部分はこれまでどおり動作します。変更は自動的に保存されます。", "설정을 누른 다음 컨트롤러에서 원하는 버튼을 누르세요. 건드리지 않은 부분은 기존처럼 동작합니다. 변경 사항은 자동으로 저장됩니다.", "点按“设置”，然后在手柄上按下想要的按键。未改动的部分保持原样。更改会自动保存。", "點按「設定」，然後在手把上按下想要的按鍵。未更動的部分維持原樣。變更會自動儲存。");
        put("Guided setup", "Configuration guidée", "Geführte Einrichtung", "Configurazione guidata", "Configuração guiada", "ガイド付き設定", "안내형 설정", "引导设置", "引導設定");
        put("Set", "Assigner", "Zuweisen", "Assegna", "Definir", "設定", "설정", "设置", "設定");
        put("Default", "Par défaut", "Standard", "Predefinito", "Padrão", "標準", "기본값", "默认", "預設");
        put("Custom", "Personnalisé", "Benutzerdefiniert", "Personalizzato", "Personalizado", "カスタム", "사용자 지정", "自定义", "自訂");
        put("Not used by the game", "Non utilisé par le jeu", "Vom Spiel nicht verwendet", "Non usato dal gioco", "Não usado pelo jogo", "ゲームでは使われません", "게임에서 사용하지 않음", "游戏未使用", "遊戲未使用");
        put("Sticks", "Sticks", "Sticks", "Stick", "Analógicos", "スティック", "스틱", "摇杆", "搖桿");
        put("Left stick", "Stick gauche", "Linker Stick", "Stick sinistro", "Analógico esquerdo", "左スティック", "왼쪽 스틱", "左摇杆", "左搖桿");
        put("Right stick", "Stick droit", "Rechter Stick", "Stick destro", "Analógico direito", "右スティック", "오른쪽 스틱", "右摇杆", "右搖桿");
        put("Tap Set and follow the steps. Only needed if a stick does not respond or moves the wrong way.", "Touchez Assigner et suivez les étapes. Utile seulement si un stick ne répond pas ou va dans le mauvais sens.", "Tippe auf Zuweisen und folge den Schritten. Nur nötig, wenn ein Stick nicht reagiert oder falsch herum steuert.", "Tocca Assegna e segui i passaggi. Serve solo se uno stick non risponde o va al contrario.", "Toque em Definir e siga os passos. Só é preciso se um analógico não responder ou se mover ao contrário.", "「設定」をタップして手順に従ってください。スティックが反応しない、または逆に動く場合のみ必要です。", "설정을 누르고 단계를 따르세요. 스틱이 반응하지 않거나 반대로 움직일 때만 필요합니다.", "点按“设置”并按步骤操作。仅在摇杆无反应或方向相反时需要。", "點按「設定」並依步驟操作。僅在搖桿無反應或方向相反時需要。");
        put("Press the button for %s", "Appuyez sur le bouton pour %s", "Drücke die Taste für %s", "Premi il tasto per %s", "Aperte o botão para %s", "%s のボタンを押してください", "%s 버튼을 누르세요", "请按下“%s”的按键", "請按下「%s」的按鍵");
        put("Press it on your controller, or Skip to keep the current one.", "Appuyez dessus sur la manette, ou Passer pour garder l'actuel.", "Drücke sie am Controller oder wähle Überspringen, um die aktuelle zu behalten.", "Premilo sul controller, oppure Salta per tenere quello attuale.", "Aperte no controle ou toque em Pular para manter o atual.", "コントローラーで押すか、「スキップ」で現在の設定を維持します。", "컨트롤러에서 누르거나 건너뛰기로 현재 설정을 유지하세요.", "在手柄上按下，或点“跳过”保留当前设置。", "在手把上按下，或點「跳過」保留目前設定。");
        put("Step %d of %d", "Étape %d sur %d", "Schritt %d von %d", "Passo %d di %d", "Passo %d de %d", "ステップ %d / %d", "%d/%d 단계", "第 %d 步，共 %d 步", "第 %d 步，共 %d 步");
        put("Skip", "Passer", "Überspringen", "Salta", "Pular", "スキップ", "건너뛰기", "跳过", "跳過");
        put("Push the left stick to the right", "Poussez le stick gauche vers la droite", "Bewege den linken Stick nach rechts", "Spingi lo stick sinistro a destra", "Mova o analógico esquerdo para a direita", "左スティックを右に倒してください", "왼쪽 스틱을 오른쪽으로 미세요", "请将左摇杆推向右侧", "請將左搖桿推向右側");
        put("Push the left stick up", "Poussez le stick gauche vers le haut", "Bewege den linken Stick nach oben", "Spingi lo stick sinistro in alto", "Mova o analógico esquerdo para cima", "左スティックを上に倒してください", "왼쪽 스틱을 위로 미세요", "请将左摇杆向上推", "請將左搖桿向上推");
        put("Push the right stick to the right", "Poussez le stick droit vers la droite", "Bewege den rechten Stick nach rechts", "Spingi lo stick destro a destra", "Mova o analógico direito para a direita", "右スティックを右に倒してください", "오른쪽 스틱을 오른쪽으로 미세요", "请将右摇杆推向右侧", "請將右搖桿推向右側");
        put("Push the right stick up", "Poussez le stick droit vers le haut", "Bewege den rechten Stick nach oben", "Spingi lo stick destro in alto", "Mova o analógico direito para cima", "右スティックを上に倒してください", "오른쪽 스틱을 위로 미세요", "请将右摇杆向上推", "請將右搖桿向上推");
        put("Push it all the way, then let go.", "Poussez-le à fond, puis relâchez.", "Bis zum Anschlag bewegen, dann loslassen.", "Spingilo fino in fondo, poi rilascialo.", "Vá até o fim e solte.", "最後まで倒してから離してください。", "끝까지 민 다음 놓으세요.", "推到底后松开。", "推到底後放開。");
        put("Restore defaults", "Rétablir les valeurs par défaut", "Standardwerte wiederherstellen", "Ripristina predefiniti", "Restaurar padrões", "初期設定に戻す", "기본값 복원", "恢复默认", "還原預設");
        put("This removes all your custom buttons and sticks.", "Cela supprime tous vos boutons et sticks personnalisés.", "Dadurch werden alle eigenen Tasten und Sticks entfernt.", "Verranno rimossi tutti i tuoi tasti e stick personalizzati.", "Isso remove todos os seus botões e analógicos personalizados.", "カスタムのボタンとスティックの設定がすべて削除されます。", "사용자 지정 버튼과 스틱이 모두 제거됩니다.", "这将移除您所有自定义的按键和摇杆。", "這將移除您所有自訂的按鍵和搖桿。");
        put("Confirm", "Valider", "Bestätigen", "Conferma", "Confirmar", "決定", "확인", "确认", "確認");
        put("Left stick click", "Clic du stick gauche", "Linker Stick drücken", "Clic stick sinistro", "Clique do analógico esquerdo", "左スティック押し込み", "왼쪽 스틱 클릭", "左摇杆按下", "左搖桿按下");
        put("Right stick click", "Clic du stick droit", "Rechter Stick drücken", "Clic stick destro", "Clique do analógico direito", "右スティック押し込み", "오른쪽 스틱 클릭", "右摇杆按下", "右搖桿按下");
        put("D-pad up", "Croix directionnelle haut", "Steuerkreuz oben", "Croce direzionale su", "Direcional para cima", "十字キー 上", "방향키 위", "方向键上", "方向鍵上");
        put("D-pad down", "Croix directionnelle bas", "Steuerkreuz unten", "Croce direzionale giù", "Direcional para baixo", "十字キー 下", "방향키 아래", "方向键下", "方向鍵下");
        put("D-pad left", "Croix directionnelle gauche", "Steuerkreuz links", "Croce direzionale sinistra", "Direcional para a esquerda", "十字キー 左", "방향키 왼쪽", "方向键左", "方向鍵左");
        put("D-pad right", "Croix directionnelle droite", "Steuerkreuz rechts", "Croce direzionale destra", "Direcional para a direita", "十字キー 右", "방향키 오른쪽", "方向键右", "方向鍵右");
        put("No controller detected. Plug it in (USB / OTG adapter or Bluetooth), then press any button.", "Aucune manette détectée. Branchez-la (USB / adaptateur OTG ou Bluetooth), puis appuyez sur un bouton.", "Kein Controller erkannt. Schließe ihn an (USB / OTG-Adapter oder Bluetooth) und drücke eine Taste.", "Nessun controller rilevato. Collegalo (USB / adattatore OTG o Bluetooth) e premi un tasto.", "Nenhum controle detectado. Conecte-o (USB / adaptador OTG ou Bluetooth) e aperte qualquer botão.", "コントローラーが見つかりません。接続（USB/OTGアダプターまたはBluetooth）してボタンを押してください。", "컨트롤러가 감지되지 않았습니다. USB/OTG 어댑터 또는 블루투스로 연결한 뒤 아무 버튼이나 누르세요.", "未检测到手柄。请连接（USB/OTG 适配器或蓝牙）后按任意键。", "未偵測到手把。請連接（USB/OTG 轉接器或藍牙）後按任意鍵。");
        put("Controller: %s", "Manette : %s", "Controller: %s", "Controller: %s", "Controle: %s", "コントローラー: %s", "컨트롤러: %s", "手柄：%s", "手把：%s");
        put("No controller connected", "Aucune manette connectée", "Kein Controller verbunden", "Nessun controller collegato", "Nenhum controle conectado", "コントローラー未接続", "연결된 컨트롤러 없음", "未连接手柄", "未連接手把");
        put("Custom mapping on", "Configuration personnalisée active", "Eigene Belegung aktiv", "Mappatura personalizzata attiva", "Mapeamento personalizado ativo", "カスタム割り当てが有効", "사용자 지정 매핑 사용 중", "已启用自定义映射", "已啟用自訂對應");
        put("Plug in a USB or Bluetooth controller. If some buttons do not do what they should, map them yourself.", "Branchez une manette USB ou Bluetooth. Si certains boutons ne font pas ce qu'ils devraient, configurez-les vous-même.", "Schließe einen USB- oder Bluetooth-Controller an. Wenn Tasten nicht das Richtige tun, belege sie selbst.", "Collega un controller USB o Bluetooth. Se alcuni tasti non fanno ciò che dovrebbero, mappali tu stesso.", "Conecte um controle USB ou Bluetooth. Se algum botão não fizer o que deveria, mapeie você mesmo.", "USBまたはBluetoothのコントローラーを接続してください。動作が合わないボタンは自分で割り当てられます。", "USB 또는 블루투스 컨트롤러를 연결하세요. 맞지 않는 버튼은 직접 매핑할 수 있습니다.", "请连接 USB 或蓝牙手柄。如果某些按键功能不对，可自行映射。", "請連接 USB 或藍牙手把。如果某些按鍵功能不對，可自行對應。");
        put("Use my mapping", "Utiliser mon mappage", "Meine Belegung verwenden", "Usa la mia mappatura", "Usar meu mapeamento", "自分の割り当てを使う", "내 매핑 사용", "使用我的映射", "使用我的對應");
        put("Turn it off to play with another controller without losing your mapping.", "Désactivez-le pour jouer avec une autre manette sans perdre votre mappage.", "Schalte es aus, um mit einem anderen Controller zu spielen, ohne deine Belegung zu verlieren.", "Disattivalo per giocare con un altro controller senza perdere la tua mappatura.", "Desative para jogar com outro controle sem perder o seu mapeamento.", "別のコントローラーで遊ぶときはオフにしてください。割り当ては保持されます。", "다른 컨트롤러로 플레이할 때는 끄세요. 매핑은 그대로 유지됩니다.", "换用其他手柄时可关闭，您的映射不会丢失。", "換用其他手把時可關閉，您的對應不會遺失。");
        put("With a controller, this menu opens with its Home (Guide) button.", "Avec une manette, ce menu s'ouvre avec son bouton Home (Guide).", "Mit einem Controller öffnet sich dieses Menü über die Home-Taste (Guide).", "Con un controller, questo menu si apre con il tasto Home (Guide).", "Com um controle, este menu abre com o botão Home (Guia).", "コントローラーのホーム（ガイド）ボタンでこのメニューを開けます。", "컨트롤러의 홈(가이드) 버튼으로 이 메뉴를 열 수 있습니다.", "使用手柄时，按其主页（Guide）键可打开此菜单。", "使用手把時，按其主頁（Guide）鍵可開啟此選單。");
        put("Reset settings", "Réinitialiser les réglages", "Einstellungen zurücksetzen", "Ripristina impostazioni", "Restaurar ajustes", "設定をリセット", "설정 초기화", "重置设置", "重設設定");
        put("Restores resolution, performance, audio and button options to their defaults. Your saves, controller mapping and button positions are kept.", "Rétablit la résolution, les performances, l'audio et les options de boutons par défaut. Vos sauvegardes, le mappage de la manette et la position des boutons sont conservés.", "Setzt Auflösung, Leistung, Audio und Tastenoptionen auf die Standardwerte zurück. Deine Spielstände, die Controller-Belegung und die Tastenpositionen bleiben erhalten.", "Ripristina risoluzione, prestazioni, audio e opzioni dei tasti ai valori predefiniti. Salvataggi, mappatura del controller e posizione dei tasti restano invariati.", "Restaura resolução, desempenho, áudio e opções de botões aos valores padrão. Seus saves, o mapeamento do controle e a posição dos botões são mantidos.", "解像度、パフォーマンス、サウンド、ボタンの設定を初期値に戻します。セーブデータ、コントローラーの割り当て、ボタンの位置は保持されます。", "해상도, 성능, 오디오, 버튼 옵션을 기본값으로 되돌립니다. 저장 데이터, 컨트롤러 매핑, 버튼 위치는 유지됩니다.", "将分辨率、性能、音频和按键选项恢复为默认值。存档、手柄映射和按键位置会保留。", "將解析度、效能、音訊和按鍵選項還原為預設值。存檔、手把對應和按鍵位置會保留。");
        put("On-screen button style", "Style des boutons à l'écran", "Stil der Bildschirmtasten", "Stile dei tasti a schermo", "Visual dos botões na tela", "画面上のボタンのスタイル", "화면 버튼 스타일", "屏幕按键样式", "螢幕按鍵樣式");
        put("Physical controller layout", "Disposition de la manette physique", "Belegung des physischen Controllers", "Layout del controller fisico", "Layout do controle físico", "物理コントローラーの配置", "물리 컨트롤러 배치", "实体手柄布局", "實體手把配置");
        put("Physical controller", "Manette physique", "Physischer Controller", "Controller fisico", "Controle físico", "物理コントローラー", "물리 컨트롤러", "实体手柄", "實體手把");
        put("PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2", "PlayStation 2 / USB PS2");
        put("On-screen buttons", "Boutons à l'écran", "Bildschirmtasten", "Tasti a schermo", "Botões na tela", "画面上のボタン", "화면 버튼", "屏幕按键", "螢幕按鍵");
        put("Switch look: virtual buttons use Nintendo Switch positions and labels.", "Aspect Switch : les boutons virtuels suivent les positions et les lettres de la Nintendo Switch.", "Switch-Optik: Die virtuellen Tasten nutzen Position und Beschriftung der Nintendo Switch.", "Aspetto Switch: i tasti virtuali usano posizioni e lettere della Nintendo Switch.", "Visual Switch: os botões virtuais seguem as posições e letras do Nintendo Switch.", "Switch風: 仮想ボタンはNintendo Switchの配置と表記を使用します。", "Switch 스타일: 가상 버튼이 Nintendo Switch의 위치와 표기를 따릅니다.", "Switch 样式：虚拟按键采用 Nintendo Switch 的位置和字母。", "Switch 樣式：虛擬按鍵採用 Nintendo Switch 的位置和字母。");
        put("Xbox look: virtual buttons use Xbox positions and labels.", "Aspect Xbox : les boutons virtuels suivent les positions et les lettres de la Xbox.", "Xbox-Optik: Die virtuellen Tasten nutzen Position und Beschriftung der Xbox.", "Aspetto Xbox: i tasti virtuali usano posizioni e lettere dell'Xbox.", "Visual Xbox: os botões virtuais seguem as posições e letras do Xbox.", "Xbox風: 仮想ボタンはXboxの配置と表記を使用します。", "Xbox 스타일: 가상 버튼이 Xbox의 위치와 표기를 따릅니다.", "Xbox 样式：虚拟按键采用 Xbox 的位置和字母。", "Xbox 樣式：虛擬按鍵採用 Xbox 的位置和字母。");
        put("Interprets physical buttons using the Nintendo Switch layout.", "Interprète les boutons physiques selon la disposition de la Nintendo Switch.", "Interpretiert die physischen Tasten nach dem Layout der Nintendo Switch.", "Interpreta i tasti fisici con il layout della Nintendo Switch.", "Interpreta os botões físicos no padrão Nintendo Switch.", "物理ボタンをNintendo Switchの配置として扱います。", "물리 버튼을 Nintendo Switch 배치로 해석합니다.", "按 Nintendo Switch 布局解读实体按键。", "依 Nintendo Switch 配置解讀實體按鍵。");
        put("Interprets physical buttons using the Xbox layout.", "Interprète les boutons physiques selon la disposition de la Xbox.", "Interpretiert die physischen Tasten nach dem Layout der Xbox.", "Interpreta i tasti fisici con il layout dell'Xbox.", "Interpreta os botões físicos no padrão Xbox.", "物理ボタンをXboxの配置として扱います。", "물리 버튼을 Xbox 배치로 해석합니다.", "按 Xbox 布局解读实体按键。", "依 Xbox 配置解讀實體按鍵。");
        put("Compatibility with PS2 USB adapters (common PC TWIN SHOCK button order).", "Compatibilité avec les adaptateurs USB PS2 (ordre de boutons courant PC TWIN SHOCK).", "Kompatibel mit PS2-USB-Adaptern (übliche PC-TWIN-SHOCK-Tastenreihenfolge).", "Compatibilità con gli adattatori USB per PS2 (ordine tasti comune PC TWIN SHOCK).", "Compatibilidade com adaptadores USB de PS2 (ordem comum PC TWIN SHOCK).", "PS2用USBアダプターに対応（一般的なPC TWIN SHOCKのボタン順）。", "PS2 USB 어댑터 호환(일반적인 PC TWIN SHOCK 버튼 순서).", "兼容 PS2 USB 转接器（常见的 PC TWIN SHOCK 按键顺序）。", "相容 PS2 USB 轉接器（常見的 PC TWIN SHOCK 按鍵順序）。");
        put("Choose only the appearance of virtual buttons. USB/Bluetooth controller layout is configured separately.", "Choisissez uniquement l'apparence des boutons virtuels. La disposition de la manette USB/Bluetooth se règle séparément.", "Wähle nur das Aussehen der virtuellen Tasten. Die Belegung von USB-/Bluetooth-Controllern wird getrennt eingestellt.", "Scegli solo l'aspetto dei tasti virtuali. Il layout del controller USB/Bluetooth si imposta a parte.", "Escolha apenas a aparência dos botões virtuais. O layout do controle USB/Bluetooth é configurado separadamente.", "仮想ボタンの見た目だけを選びます。USB/Bluetoothコントローラーの配置は別に設定します。", "가상 버튼의 모양만 선택합니다. USB/블루투스 컨트롤러 배치는 따로 설정합니다.", "此项仅选择虚拟按键的外观。USB/蓝牙手柄的布局需单独设置。", "此項僅選擇虛擬按鍵的外觀。USB/藍牙手把的配置需另外設定。");
        put("For PS2 USB adapters, select PlayStation 2 / USB PS2. The on-screen button appearance will not change.", "Pour les adaptateurs USB PS2, choisissez PlayStation 2 / USB PS2. L'apparence des boutons à l'écran ne change pas.", "Für PS2-USB-Adapter wähle PlayStation 2 / USB PS2. Das Aussehen der Bildschirmtasten ändert sich nicht.", "Per gli adattatori USB PS2 scegli PlayStation 2 / USB PS2. L'aspetto dei tasti a schermo non cambia.", "Para adaptadores USB de PS2, selecione PlayStation 2 / USB PS2. O visual dos botões na tela não muda.", "PS2用USBアダプターの場合は「PlayStation 2 / USB PS2」を選んでください。画面上のボタンの見た目は変わりません。", "PS2 USB 어댑터는 PlayStation 2 / USB PS2를 선택하세요. 화면 버튼의 모양은 바뀌지 않습니다.", "使用 PS2 USB 转接器时，请选择 PlayStation 2 / USB PS2。屏幕按键的外观不会改变。", "使用 PS2 USB 轉接器時，請選擇 PlayStation 2 / USB PS2。螢幕按鍵的外觀不會改變。");
        put("PlayStation 2", "PlayStation 2", "PlayStation 2", "PlayStation 2", "PlayStation 2", "PlayStation 2", "PlayStation 2", "PlayStation 2", "PlayStation 2");
        put("Use PlayStation 2 controller button positions (Cross confirms, Circle goes back).",
                "Utiliser la disposition de la manette PlayStation 2 (Croix valide, Rond annule).",
                "Tastenanordnung des PlayStation-2-Controllers verwenden (Kreuz bestätigt, Kreis geht zurück).",
                "Usa la disposizione del controller PlayStation 2 (Croce conferma, Cerchio torna indietro).",
                "Usa o posicionamento do controle de PlayStation 2 (Cross confirma, Circle volta).",
                "PlayStation 2 コントローラーのボタン配置を使用します（×で決定、○で戻る）。",
                "PlayStation 2 컨트롤러 버튼 배치를 사용합니다(× 확인, ○ 뒤로).",
                "使用 PlayStation 2 手柄按键布局（×确认，○返回）。",
                "使用 PlayStation 2 手把按鍵配置（×確認，○返回）。");
        put("Use Xbox button positions and labels.", "Utiliser la disposition et les symboles Xbox.",
                "Xbox-Tastenanordnung und -Beschriftung verwenden.", "Usa la disposizione e le etichette Xbox.",
                "Usa o posicionamento e os símbolos Xbox.", "Xbox 配置とボタン表記を使用します。",
                "Xbox 버튼 배치와 표기를 사용합니다.", "使用 Xbox 按键布局和标记。", "使用 Xbox 按鍵配置和標記。");
        put("Controls position", "Position des commandes", "Position der Steuerung", "Posizione dei comandi",
                "Posição dos controles", "操作ボタンの配置", "컨트롤 위치", "按键位置", "按鍵位置");
        put("Move", "Déplacer", "Verschieben", "Sposta", "Mover", "移動", "이동", "移动", "移動");
        put("Saves", "Sauvegardes", "Spielstände", "Salvataggi", "Jogos salvos", "セーブデータ", "저장 데이터", "存档",
                "存檔");
        put("Import", "Importer", "Importieren", "Importa", "Importar", "インポート", "가져오기", "导入", "匯入");
        put("Export", "Exporter", "Exportieren", "Esporta", "Exportar", "エクスポート", "내보내기", "导出", "匯出");
        // Status and the play button
        put("All-files access is needed to read the game data.",
                "L'accès à tous les fichiers est nécessaire pour lire les données du jeu.",
                "Für die Spieldaten wird Zugriff auf alle Dateien benötigt.",
                "Serve l'accesso a tutti i file per leggere i dati del gioco.",
                "É preciso o acesso a todos os arquivos para ler os dados do jogo.",
                "ゲームデータを読み込むには、すべてのファイルへのアクセス許可が必要です。",
                "게임 데이터를 읽으려면 모든 파일 액세스 권한이 필요합니다.",
                "需要“所有文件访问权限”才能读取游戏数据。",
                "需要「所有檔案存取權」才能讀取遊戲資料。");
        put("Grant access", "Autoriser l'accès", "Zugriff erlauben", "Concedi l'accesso", "Permitir acesso",
                "アクセスを許可", "액세스 허용", "授予权限", "授予權限");
        put("No game data found in Internal storage/%s (exefs, extract, spirv) from your own copy of the game.",
                "Aucune donnée de jeu dans Stockage interne/%s (exefs, extract, spirv) issue de votre propre copie du jeu.",
                "Keine Spieldaten in Interner Speicher/%s (exefs, extract, spirv) aus deiner eigenen Kopie des Spiels.",
                "Nessun dato di gioco in Memoria interna/%s (exefs, extract, spirv) dalla tua copia del gioco.",
                "Nenhum dado do jogo em Armazenamento interno/%s (exefs, extract, spirv) da sua própria cópia do jogo.",
                "内部ストレージ/%s に、ご自身のゲームから用意したデータ（exefs、extract、spirv）が見つかりません。",
                "내부 저장소/%s 에서 본인 소유 게임의 데이터(exefs, extract, spirv)를 찾을 수 없습니다.",
                "在 内部存储/%s 中找不到从你自己的游戏副本准备的数据（exefs、extract、spirv）。",
                "在 內部儲存空間/%s 中找不到從你自己的遊戲副本準備的資料（exefs、extract、spirv）。");
        put("Internal storage/%s/exefs/main is not Persona 3 Portable 1.0.0 (build %s). Copy the exefs of the base game, without the update.",
                "Stockage interne/%s/exefs/main n'est pas Persona 3 Portable 1.0.0 (build %s). Copiez l'exefs du jeu de base, sans la mise à jour.",
                "Interner Speicher/%s/exefs/main ist nicht Persona 3 Portable 1.0.0 (Build %s). Kopiere das exefs des Grundspiels, ohne das Update.",
                "Memoria interna/%s/exefs/main non è Persona 3 Portable 1.0.0 (build %s). Copia l'exefs del gioco base, senza l'aggiornamento.",
                "Armazenamento interno/%s/exefs/main não é Persona 3 Portable 1.0.0 (build %s). Copie o exefs do jogo base, sem a atualização.",
                "内部ストレージ/%s/exefs/main は Persona 3 Portable 1.0.0 ではありません（ビルド %s）。アップデートを含まない本体の exefs をコピーしてください。",
                "내부 저장소/%s/exefs/main 은(는) Persona 3 Portable 1.0.0 이 아닙니다(빌드 %s). 업데이트가 없는 기본 게임의 exefs 를 복사하세요.",
                "内部存储/%s/exefs/main 不是 Persona 3 Portable 1.0.0（版本 %s）。请复制不含更新的本体游戏的 exefs。",
                "內部儲存空間/%s/exefs/main 不是 Persona 3 Portable 1.0.0（版本 %s）。請複製不含更新的本體遊戲的 exefs。");
        put("Look again", "Chercher à nouveau", "Erneut suchen", "Cerca di nuovo", "Procurar de novo", "再検索",
                "다시 찾기", "重新查找", "重新尋找");
        put("Data ready: %s", "Données prêtes : %s", "Daten bereit: %s", "Dati pronti: %s", "Dados prontos: %s",
                "データ準備完了：%s", "데이터 준비됨: %s", "数据就绪：%s", "資料就緒：%s");
        put("Play", "Jouer", "Spielen", "Gioca", "Jogar", "プレイ", "플레이", "开始游戏", "開始遊戲");
        // Saves
        put("Import saves", "Importer des sauvegardes", "Spielstände importieren", "Importa salvataggi",
                "Importar jogos salvos", "セーブデータのインポート", "저장 데이터 가져오기", "导入存档", "匯入存檔");
        put("Pick a ZIP file or a folder with Persona 3 Portable saves (the DATA01, DATA02... and SYSTEM folders, as JKSV or "
                        + "Checkpoint export them, or the ZIP the Export button makes). Your current saves are copied "
                        + "aside first.",
                "Choisissez un fichier ZIP ou un dossier avec des sauvegardes de Persona 3 Portable (les dossiers DATA01, "
                        + "DATA02... et SYSTEM, tels que JKSV ou Checkpoint les exportent, ou le ZIP créé par le bouton "
                        + "Exporter). Vos sauvegardes actuelles sont copiées à part avant.",
                "Wähle eine ZIP-Datei oder einen Ordner mit Spielständen von Persona 3 Portable (die Ordner DATA01, "
                        + "DATA02... und SYSTEM, wie JKSV oder Checkpoint sie exportieren, oder die ZIP-Datei der "
                        + "Exportieren-Taste). Deine aktuellen Spielstände werden vorher gesichert.",
                "Scegli un file ZIP o una cartella con salvataggi di Persona 3 Portable (le cartelle DATA01, DATA02... e "
                        + "SYSTEM, come le esportano JKSV o Checkpoint, o lo ZIP creato dal pulsante Esporta). Prima "
                        + "viene fatta una copia dei salvataggi attuali.",
                "Escolha um arquivo ZIP ou uma pasta com jogos salvos de Persona 3 Portable (as pastas DATA01, DATA02... e "
                        + "SYSTEM, como o JKSV ou o Checkpoint exportam, ou o ZIP que o botão Exportar cria). Antes, é "
                        + "feita uma cópia dos seus jogos salvos atuais.",
                "Persona 3 Portable のセーブデータが入った ZIP ファイルまたはフォルダを選んでください（JKSV や Checkpoint "
                        + "が書き出す DATA01、DATA02…と SYSTEM フォルダ、またはエクスポートボタンで作った ZIP）。"
                        + "先に現在のセーブデータのコピーを取ります。",
                "Persona 3 Portable 저장 데이터가 든 ZIP 파일이나 폴더를 선택하세요 (JKSV나 Checkpoint가 내보내는 DATA01, "
                        + "DATA02... 및 SYSTEM 폴더, 또는 내보내기 버튼으로 만든 ZIP). 먼저 현재 저장 데이터를 따로 "
                        + "복사해 둡니다.",
                "请选择包含 Persona 3 Portable 存档的 ZIP 文件或文件夹（JKSV 或 Checkpoint 导出的 DATA01、DATA02… 和 "
                        + "SYSTEM 文件夹，或“导出”按钮生成的 ZIP）。会先备份你当前的存档。",
                "請選擇包含 Persona 3 Portable 存檔的 ZIP 檔案或資料夾（JKSV 或 Checkpoint 匯出的 DATA01、DATA02… 和 "
                        + "SYSTEM 資料夾，或「匯出」按鈕產生的 ZIP）。會先備份你目前的存檔。");
        put("ZIP file", "Fichier ZIP", "ZIP-Datei", "File ZIP", "Arquivo ZIP", "ZIP ファイル", "ZIP 파일", "ZIP 文件",
                "ZIP 檔案");
        put("Folder", "Dossier", "Ordner", "Cartella", "Pasta", "フォルダ", "폴더", "文件夹", "資料夾");
        put("Cancel", "Annuler", "Abbrechen", "Annulla", "Cancelar", "キャンセル", "취소", "取消", "取消");
        put("No saves found", "Aucune sauvegarde trouvée", "Keine Spielstände gefunden", "Nessun salvataggio trovato",
                "Nenhum jogo salvo encontrado", "セーブデータが見つかりません", "저장 데이터를 찾을 수 없음", "未找到存档",
                "找不到存檔");
        put("No Persona 3 Portable saves there: look for the DATA01, DATA02... or SYSTEM folders.",
                "Aucune sauvegarde de Persona 3 Portable ici : cherchez les dossiers DATA01, DATA02... ou SYSTEM.",
                "Dort sind keine Spielstände von Persona 3 Portable: suche die Ordner DATA01, DATA02... oder SYSTEM.",
                "Lì non ci sono salvataggi di Persona 3 Portable: cerca le cartelle DATA01, DATA02... o SYSTEM.",
                "Não há jogos salvos de Persona 3 Portable aí: procure as pastas DATA01, DATA02... ou SYSTEM.",
                "そこには Persona 3 Portable のセーブデータがありません。DATA01、DATA02…または SYSTEM フォルダを探してください。",
                "그곳에는 Persona 3 Portable 저장 데이터가 없습니다. DATA01, DATA02... 또는 SYSTEM 폴더를 찾으세요.",
                "那里没有 Persona 3 Portable 的存档：请找 DATA01、DATA02… 或 SYSTEM 文件夹。",
                "那裡沒有 Persona 3 Portable 的存檔：請找 DATA01、DATA02… 或 SYSTEM 資料夾。");
        put("system settings only", "réglages système uniquement", "nur Systemeinstellungen",
                "solo impostazioni di sistema", "apenas configurações do sistema", "システム設定のみ", "시스템 설정만",
                "仅系统设置", "僅系統設定");
        put("slots %s", "emplacements %s", "Plätze %s", "slot %s", "espaços %s", "スロット %s", "슬롯 %s", "存档位 %s",
                "存檔位 %s");
        put("\n\nYour previous saves are in user/%s.", "\n\nVos sauvegardes précédentes sont dans user/%s.",
                "\n\nDeine bisherigen Spielstände liegen in user/%s.", "\n\nI salvataggi precedenti sono in user/%s.",
                "\n\nSeus jogos salvos anteriores estão em user/%s.", "\n\n以前のセーブデータは user/%s にあります。",
                "\n\n이전 저장 데이터는 user/%s 에 있습니다.", "\n\n你之前的存档在 user/%s。", "\n\n你之前的存檔在 user/%s。");
        put("Saves imported", "Sauvegardes importées", "Spielstände importiert", "Salvataggi importati",
                "Jogos salvos importados", "セーブデータをインポートしました", "저장 데이터를 가져왔습니다", "存档已导入",
                "存檔已匯入");
        put("%d files (%s). Open them from Load Game.", "%d fichiers (%s). Ouvrez-les depuis Charger.",
                "%d Dateien (%s). Öffne sie über Laden.", "%d file (%s). Aprili da Carica partita.",
                "%d arquivos (%s). Abra-os em Carregar jogo.", "%d 個のファイル（%s）。ロードから開いてください。",
                "파일 %d개 (%s). 불러오기에서 여세요.", "%d 个文件（%s）。请从“读取存档”打开。",
                "%d 個檔案（%s）。請從「讀取存檔」開啟。");
        put("Import failed", "Échec de l'importation", "Import fehlgeschlagen", "Importazione non riuscita",
                "Falha na importação", "インポートできませんでした", "가져오기 실패", "导入失败", "匯入失敗");
        put("No saves", "Aucune sauvegarde", "Keine Spielstände", "Nessun salvataggio", "Nenhum jogo salvo",
                "セーブデータなし", "저장 데이터 없음", "没有存档", "沒有存檔");
        put("There are no saves yet.", "Il n'y a pas encore de sauvegarde.", "Es gibt noch keine Spielstände.",
                "Non ci sono ancora salvataggi.", "Ainda não há jogos salvos.", "まだセーブデータがありません。",
                "아직 저장 데이터가 없습니다.", "还没有存档。", "還沒有存檔。");
        put("Saves exported", "Sauvegardes exportées", "Spielstände exportiert", "Salvataggi esportati",
                "Jogos salvos exportados", "セーブデータをエクスポートしました", "저장 데이터를 내보냈습니다", "存档已导出",
                "存檔已匯出");
        put("Saved to Download/%s. The Import button takes it back as is.",
                "Enregistré dans Download/%s. Le bouton Importer le reprend tel quel.",
                "Gespeichert in Download/%s. Die Importieren-Taste übernimmt die Datei unverändert.",
                "Salvato in Download/%s. Il pulsante Importa lo riprende così com'è.",
                "Salvo em Download/%s. O botão Importar o aceita como está.",
                "Download/%s に保存しました。インポートボタンでそのまま読み込めます。",
                "Download/%s 에 저장했습니다. 가져오기 버튼으로 그대로 불러올 수 있습니다.",
                "已保存到 Download/%s。可用“导入”按钮原样导入。",
                "已儲存到 Download/%s。可用「匯入」按鈕原樣匯入。");
        put("Export failed", "Échec de l'exportation", "Export fehlgeschlagen", "Esportazione non riuscita",
                "Falha na exportação", "エクスポートできませんでした", "내보내기 실패", "导出失败", "匯出失敗");
        // The controls editor
        put("Drag the controls where you want them.\nThe d-pad and A B X Y move together. Red: they touch.",
                "Faites glisser les commandes où vous voulez.\nLa croix et A B X Y bougent ensemble. En rouge : elles se touchent.",
                "Ziehe die Tasten an die gewünschte Stelle.\nSteuerkreuz und A B X Y bewegen sich gemeinsam. Rot: sie berühren sich.",
                "Trascina i comandi dove vuoi.\nLa croce direzionale e A B X Y si muovono insieme. In rosso: si toccano.",
                "Arraste os controles para onde quiser.\nO direcional e A B X Y se movem juntos. Em vermelho: estão se tocando.",
                "操作ボタンを好きな位置へドラッグしてください。\n十字ボタンと A B X Y は一緒に動きます。赤：重なっています。",
                "컨트롤을 원하는 곳으로 끌어 놓으세요.\n방향 버튼과 A B X Y는 함께 움직입니다. 빨간색: 서로 닿음.",
                "把按键拖到你想要的位置。\n十字键和 A B X Y 会一起移动。红色：互相重叠。",
                "把按鍵拖到你想要的位置。\n十字鍵和 A B X Y 會一起移動。紅色：互相重疊。");
        put("Reset", "Réinitialiser", "Zurücksetzen", "Ripristina", "Restaurar", "リセット", "초기화", "重置", "重設");
        put("Save", "Enregistrer", "Speichern", "Salva", "Salvar", "保存", "저장", "保存", "儲存");
        put("Controls saved", "Commandes enregistrées", "Steuerung gespeichert", "Comandi salvati", "Controles salvos",
                "保存しました", "저장했습니다", "已保存", "已儲存");
        put("Could not write config.txt", "Impossible d'écrire config.txt", "config.txt konnte nicht geschrieben werden",
                "Impossibile scrivere config.txt", "Não foi possível gravar config.txt", "config.txt を書き込めませんでした",
                "config.txt 를 쓸 수 없습니다", "无法写入 config.txt", "無法寫入 config.txt");
        // The game file, its preparation and the icon
        put("Game file (.nsp / .xci)", "Fichier du jeu (.nsp / .xci)", "Spieldatei (.nsp / .xci)", "File del gioco (.nsp / .xci)", "Arquivo do jogo (.nsp / .xci)", "ゲームファイル (.nsp / .xci)", "게임 파일 (.nsp / .xci)", "游戏文件 (.nsp / .xci)", "遊戲檔案 (.nsp / .xci)");
        put("Choose", "Choisir", "Auswählen", "Scegli", "Escolher", "選択", "선택", "选择", "選擇");
        put("Keys (prod.keys)", "Clés (prod.keys)", "Schlüssel (prod.keys)", "Chiavi (prod.keys)", "Chaves (prod.keys)", "キー (prod.keys)", "키 (prod.keys)", "密钥 (prod.keys)", "金鑰 (prod.keys)");
        put("Icon", "Icône", "Symbol", "Icona", "Ícone", "アイコン", "아이콘", "图标", "圖示");
        put("Choose a picture", "Choisir une image", "Bild auswählen", "Scegli un'immagine", "Escolher uma imagem", "画像を選択", "이미지 선택", "选择图片", "選擇圖片");
        put("Choose your game file (a Persona 3 Portable 1.0.0 .nsp or .xci) and your prod.keys.", "Choisissez le fichier de votre jeu (un .nsp ou .xci de Persona 3 Portable 1.0.0) et votre prod.keys.", "Wähle deine Spieldatei (eine .nsp oder .xci von Persona 3 Portable 1.0.0) und deine prod.keys.", "Scegli il file del tuo gioco (un .nsp o .xci di Persona 3 Portable 1.0.0) e il tuo prod.keys.", "Escolha o arquivo do seu jogo (um .nsp ou .xci de Persona 3 Portable 1.0.0) e o seu prod.keys.", "ゲームファイル（Persona 3 Portable 1.0.0 の .nsp または .xci）と prod.keys を選んでください。", "게임 파일(Persona 3 Portable 1.0.0 의 .nsp 또는 .xci)과 prod.keys 를 선택하세요.", "请选择你的游戏文件（Persona 3 Portable 1.0.0 的 .nsp 或 .xci）和 prod.keys。", "請選擇你的遊戲檔案（Persona 3 Portable 1.0.0 的 .nsp 或 .xci）和 prod.keys。");
        put("Choose the game", "Choisir le jeu", "Spiel auswählen", "Scegli il gioco", "Escolher o jogo", "ゲームを選択", "게임 선택", "选择游戏", "選擇遊戲");
        put("The game file can no longer be read (%s): choose it again.", "Le fichier du jeu ne peut plus être lu (%s) : choisissez-le à nouveau.", "Die Spieldatei kann nicht mehr gelesen werden (%s): wähle sie erneut aus.", "Il file del gioco non è più leggibile (%s): sceglilo di nuovo.", "O arquivo do jogo não pode mais ser lido (%s): escolha-o de novo.", "ゲームファイル (%s) を読み込めなくなりました。もう一度選んでください。", "게임 파일(%s)을 더 이상 읽을 수 없습니다. 다시 선택하세요.", "无法再读取游戏文件（%s）：请重新选择。", "無法再讀取遊戲檔案（%s）：請重新選擇。");
        put("Your prod.keys file is missing.", "Il manque votre fichier prod.keys.", "Deine prod.keys-Datei fehlt.", "Manca il tuo file prod.keys.", "Falta o seu arquivo prod.keys.", "prod.keys ファイルがありません。", "prod.keys 파일이 없습니다.", "缺少你的 prod.keys 文件。", "缺少你的 prod.keys 檔案。");
        put("Choose prod.keys", "Choisir prod.keys", "prod.keys auswählen", "Scegli prod.keys", "Escolher prod.keys", "prod.keys を選択", "prod.keys 선택", "选择 prod.keys", "選擇 prod.keys");
        put("Game: %s. It needs preparing: once, a few minutes.", "Jeu : %s. Il doit être préparé : une seule fois, quelques minutes.", "Spiel: %s. Es muss vorbereitet werden: einmalig, einige Minuten.", "Gioco: %s. Va preparato: una sola volta, qualche minuto.", "Jogo: %s. Precisa ser preparado: só uma vez, alguns minutos.", "ゲーム：%s。準備が必要です（最初の一度だけ、数分）。", "게임: %s. 준비가 필요합니다(한 번만, 몇 분).", "游戏：%s。需要准备：仅一次，几分钟。", "遊戲：%s。需要準備：僅一次，幾分鐘。");
        put("Prepare the game", "Préparer le jeu", "Spiel vorbereiten", "Prepara il gioco", "Preparar o jogo", "ゲームを準備", "게임 준비", "准备游戏", "準備遊戲");
        put("Game ready: %s", "Jeu prêt : %s", "Spiel bereit: %s", "Gioco pronto: %s", "Jogo pronto: %s", "ゲームの準備完了：%s", "게임 준비됨: %s", "游戏就绪：%s", "遊戲就緒：%s");
        put("Not a game file", "Ce n'est pas un fichier de jeu", "Keine Spieldatei", "Non è un file di gioco", "Não é um arquivo de jogo", "ゲームファイルではありません", "게임 파일이 아닙니다", "不是游戏文件", "不是遊戲檔案");
        put("Choose the base game's .nsp or .xci file (not the update's).", "Choisissez le fichier .nsp ou .xci du jeu de base (pas celui de la mise à jour).", "Wähle die .nsp- oder .xci-Datei des Grundspiels (nicht die des Updates).", "Scegli il file .nsp o .xci del gioco base (non quello dell'aggiornamento).", "Escolha o arquivo .nsp ou .xci do jogo base (não o da atualização).", "本体ゲームの .nsp または .xci を選んでください（アップデートのものではありません）。", "기본 게임의 .nsp 또는 .xci 파일을 선택하세요(업데이트 파일이 아님).", "请选择本体游戏的 .nsp 或 .xci 文件（不是更新文件）。", "請選擇本體遊戲的 .nsp 或 .xci 檔案（不是更新檔案）。");
        put("Not a keys file", "Ce n'est pas un fichier de clés", "Keine Schlüsseldatei", "Non è un file di chiavi", "Não é um arquivo de chaves", "キーファイルではありません", "키 파일이 아닙니다", "不是密钥文件", "不是金鑰檔案");
        put("That file has no keys (header_key). Choose your console's prod.keys.", "Ce fichier ne contient pas les clés (header_key). Choisissez le prod.keys de votre console.", "Diese Datei enthält keine Schlüssel (header_key). Wähle die prod.keys deiner Konsole.", "Quel file non contiene le chiavi (header_key). Scegli il prod.keys della tua console.", "Esse arquivo não tem as chaves (header_key). Escolha o prod.keys do seu console.", "このファイルにはキー（header_key）がありません。お使いの本体の prod.keys を選んでください。", "이 파일에는 키(header_key)가 없습니다. 본체의 prod.keys 를 선택하세요.", "该文件不含密钥（header_key）。请选择你主机的 prod.keys。", "該檔案不含金鑰（header_key）。請選擇你主機的 prod.keys。");
        put("The game could not be opened", "Impossible d'ouvrir le jeu", "Das Spiel konnte nicht geöffnet werden", "Impossibile aprire il gioco", "Não foi possível abrir o jogo", "ゲームを開けませんでした", "게임을 열 수 없습니다", "无法打开游戏", "無法開啟遊戲");
        put("Your home screen does not support shortcuts.", "Votre écran d'accueil ne prend pas en charge les raccourcis.", "Dein Startbildschirm unterstützt keine Verknüpfungen.", "La tua schermata Home non supporta le scorciatoie.", "Sua tela inicial não aceita atalhos.", "ホーム画面がショートカットに対応していません。", "홈 화면이 바로가기를 지원하지 않습니다.", "你的主屏幕不支持快捷方式。", "你的主畫面不支援捷徑。");
        put("Accept the prompt to put the shortcut with your picture on the home screen. The icon in the app drawer stays: Android does not let an app change its own.", "Acceptez la demande pour placer le raccourci avec votre image sur l'écran d'accueil. L'icône du tiroir d'applications ne change pas : Android ne laisse pas une app changer la sienne.", "Bestätige die Anfrage, um die Verknüpfung mit deinem Bild auf den Startbildschirm zu legen. Das Symbol in der App-Übersicht bleibt: Android lässt Apps ihr eigenes nicht ändern.", "Accetta la richiesta per mettere la scorciatoia con la tua immagine nella schermata Home. L'icona nel cassetto delle app resta: Android non lascia che un'app cambi la propria.", "Aceite o aviso para colocar o atalho com sua imagem na tela inicial. O ícone na gaveta de apps continua: o Android não deixa um app mudar o próprio.", "表示される確認を許可すると、画像付きのショートカットがホーム画面に追加されます。アプリ一覧のアイコンは変わりません（Android ではアプリが自分のアイコンを変更できません）。", "확인 창을 수락하면 이미지가 들어간 바로가기가 홈 화면에 추가됩니다. 앱 서랍의 아이콘은 그대로입니다(Android 는 앱이 자신의 아이콘을 바꾸지 못하게 합니다).", "接受提示即可将带有你图片的快捷方式放到主屏幕。应用抽屉中的图标不变：Android 不允许应用更改自己的图标。", "接受提示即可將帶有你圖片的捷徑放到主畫面。應用程式抽屜中的圖示不變：Android 不允許應用程式更改自己的圖示。");
        put("That picture could not be used.", "Impossible d'utiliser cette image.", "Dieses Bild kann nicht verwendet werden.", "Impossibile usare quell'immagine.", "Não foi possível usar essa imagem.", "その画像は使用できませんでした。", "그 이미지를 사용할 수 없습니다.", "无法使用该图片。", "無法使用該圖片。");
        put("Preparing the game", "Préparation du jeu", "Spiel wird vorbereitet", "Preparazione del gioco", "Preparando o jogo", "ゲームを準備中", "게임 준비 중", "正在准备游戏", "正在準備遊戲");
        put("This is needed only once. Keep the app open until it ends (a few minutes).", "Une seule fois suffit. Laissez l'app ouverte jusqu'à la fin (quelques minutes).", "Das ist nur einmal nötig. Lass die App geöffnet, bis es fertig ist (einige Minuten).", "Serve una sola volta. Tieni l'app aperta finché non termina (qualche minuto).", "Só é preciso uma vez. Deixe o app aberto até terminar (alguns minutos).", "最初の一度だけ必要です。終わるまでアプリを開いたままにしてください（数分）。", "한 번만 필요합니다. 끝날 때까지 앱을 열어 두세요(몇 분).", "只需一次。请保持应用打开直到完成（几分钟）。", "只需一次。請保持應用程式開啟直到完成（幾分鐘）。");
        put("Back", "Retour", "Zurück", "Indietro", "Voltar", "戻る", "뒤로", "返回", "返回");
        put("Opening the game…", "Ouverture du jeu…", "Spiel wird geöffnet…", "Apertura del gioco…", "Abrindo o jogo…", "ゲームを開いています…", "게임을 여는 중…", "正在打开游戏…", "正在開啟遊戲…");
        put("Done. You can play now.", "Terminé. Vous pouvez jouer.", "Fertig. Du kannst jetzt spielen.", "Fatto. Ora puoi giocare.", "Pronto. Já pode jogar.", "完了しました。プレイできます。", "완료되었습니다. 이제 플레이할 수 있습니다.", "完成。现在可以玩了。", "完成。現在可以玩了。");
        put("The game could not be prepared: ", "Le jeu n'a pas pu être préparé : ", "Das Spiel konnte nicht vorbereitet werden: ", "Impossibile preparare il gioco: ", "Não foi possível preparar o jogo: ", "ゲームを準備できませんでした：", "게임을 준비할 수 없습니다: ", "无法准备游戏：", "無法準備遊戲：");
        put("Extracting the game's shaders (%d of %d)…", "Extraction des shaders du jeu (%d sur %d)…", "Shader des Spiels werden extrahiert (%d von %d)…", "Estrazione degli shader del gioco (%d di %d)…", "Extraindo os shaders do jogo (%d de %d)…", "ゲームのシェーダーを抽出中（%d / %d）…", "게임 셰이더 추출 중(%d / %d)…", "正在提取游戏着色器（%d / %d）…", "正在擷取遊戲著色器（%d / %d）…");
        put("Translating the shaders (%d of %d)…", "Traduction des shaders (%d sur %d)…", "Shader werden übersetzt (%d von %d)…", "Traduzione degli shader (%d di %d)…", "Traduzindo os shaders (%d de %d)…", "シェーダーを変換中（%d / %d）…", "셰이더 변환 중(%d / %d)…", "正在转换着色器（%d / %d）…", "正在轉換著色器（%d / %d）…");
        put("Finishing…", "Finalisation…", "Wird abgeschlossen…", "Completamento…", "Finalizando…", "仕上げ中…", "마무리 중…", "正在完成…", "正在完成…");
        // Save import messages
        put("Select a backup ZIP or the folder containing the save files. Your current saves will be backed up before importing.",
                "Choisissez un ZIP de sauvegarde ou le dossier contenant les fichiers de sauvegarde. Vos sauvegardes actuelles seront copiées avant l’importation.",
                "Wähle ein Backup-ZIP oder den Ordner mit den Speicherdaten. Deine aktuellen Spielstände werden vor dem Import gesichert.",
                "Seleziona il file ZIP di backup o la cartella che contiene i salvataggi. I salvataggi attuali saranno copiati prima dell’importazione.",
                "Selecione o ZIP de backup ou a pasta que contém os arquivos salvos. Suas partidas atuais serão copiadas para um backup antes da importação.",
                "バックアップ ZIP またはセーブファイルを含むフォルダーを選択してください。インポート前に現在のセーブデータをバックアップします。",
                "백업 ZIP 또는 저장 파일이 들어 있는 폴더를 선택하세요. 가져오기 전에 현재 세이브를 백업합니다。",
                "选择备份 ZIP 或包含存档文件的文件夹。导入前会先备份当前存档。",
                "選擇備份 ZIP 或包含存檔檔案的資料夾。匯入前會先備份目前的存檔。");
        put("No valid save files were found in that ZIP or folder. Choose a P3P backup or the correct save folder.",
                "Aucun fichier de sauvegarde valide n’a été trouvé dans ce ZIP ou dossier. Choisissez une sauvegarde P3P ou le bon dossier.",
                "In diesem ZIP oder Ordner wurden keine gültigen Speicherdaten gefunden. Wähle ein P3P-Backup oder den richtigen Speicherordner.",
                "Nessun file di salvataggio valido trovato in questo ZIP o cartella. Seleziona un backup P3P o la cartella corretta.",
                "Não encontrei arquivos de save válidos nesse ZIP ou pasta. Escolha um backup exportado pelo P3P ou a pasta correta dos saves.",
                "この ZIP またはフォルダーに有効なセーブデータがありません。P3P のバックアップか正しいセーブフォルダーを選択してください。",
                "이 ZIP 또는 폴더에서 유효한 세이브 파일을 찾지 못했습니다. P3P 백업이나 올바른 세이브 폴더를 선택하세요。",
                "此 ZIP 或文件夹中没有找到有效存档。请选择 P3P 备份或正确的存档文件夹。",
                "此 ZIP 或資料夾中找不到有效存檔。請選擇 P3P 備份或正確的存檔資料夾。");
        put("%d files restored successfully.",
                "%d fichiers restaurés avec succès.", "%d Dateien erfolgreich wiederhergestellt.",
                "%d file ripristinati correttamente.", "%d arquivos restaurados com sucesso.",
                "%d 個のファイルを復元しました。", "%d개 파일을 성공적으로 복원했습니다.",
                "已成功恢复 %d 个文件。", "已成功還原 %d 個檔案。");
        put("\n\nPrevious backup: user/%s.",
                "\n\nSauvegarde précédente : user/%s.", "\n\nVorheriges Backup: user/%s.",
                "\n\nBackup precedente: user/%s.", "\n\nBackup anterior: user/%s.",
                "\n\n以前のバックアップ: user/%s。", "\n\n이전 백업: user/%s.",
                "\n\n之前的备份：user/%s。", "\n\n先前的備份：user/%s。");

        put("Saves restored",
                "Sauvegardes restaurées", "Spielstände wiederhergestellt", "Salvataggi ripristinati",
                "Partidas restauradas", "セーブデータを復元しました", "세이브를 복원했습니다",
                "存档已恢复", "存檔已還原");
        put("No saves found",
                "Aucune sauvegarde trouvée", "Keine Spielstände gefunden", "Nessun salvataggio trovato",
                "Nenhum save encontrado", "セーブデータが見つかりません", "세이브를 찾을 수 없습니다",
                "未找到存档", "找不到存檔");
        // Save screen and import chooser: complete translations for the launcher UI.
        put("PROTECT YOUR PROGRESS", "PROTÉGEZ VOTRE PROGRESSION", "SCHÜTZE DEINEN SPIELSTAND", "PROTEGGI I TUOI PROGRESSI", "PROTEJA SEU PROGRESSO", "セーブデータを守ろう", "진행 상황을 보호하세요", "保护你的游戏进度", "保護你的遊戲進度");
        put("Import a backup ZIP or a save folder. Export your saves to keep a backup or move them to another device.",
                "Importez une sauvegarde ZIP ou un dossier de sauvegarde. Exportez vos sauvegardes pour les conserver ou les transférer.",
                "Importiere ein ZIP-Backup oder einen Spielstandsordner. Exportiere Spielstände zur Sicherung oder Übertragung.",
                "Importa un backup ZIP o una cartella di salvataggi. Esporta i salvataggi per conservarli o trasferirli.",
                "Importe um backup ZIP ou uma pasta de saves. Exporte suas partidas para guardar ou transferir para outro aparelho.",
                "ZIPバックアップまたはセーブフォルダーをインポートできます。セーブデータをエクスポートして保管・転送できます。",
                "ZIP 백업 또는 세이브 폴더를 가져오세요. 세이브를 내보내 보관하거나 다른 기기로 옮길 수 있습니다.",
                "导入 ZIP 备份或存档文件夹。导出存档以备份或转移到其他设备。",
                "匯入 ZIP 備份或存檔資料夾。匯出存檔以備份或轉移到其他裝置。");
        put("↓  Import", "↓  Importer", "↓  Importieren", "↓  Importa", "↓  Importar", "↓  インポート", "↓  가져오기", "↓  导入", "↓  匯入");
        put("↑  Export", "↑  Exporter", "↑  Exportieren", "↑  Esporta", "↑  Exportar", "↑  エクスポート", "↑  내보내기", "↑  导出", "↑  匯出");
        put("A backup of your current saves is created before importing.",
                "Une sauvegarde de vos données actuelles est créée avant l'importation.",
                "Vor dem Import wird eine Sicherung deiner aktuellen Spielstände erstellt.",
                "Prima dell'importazione viene creato un backup dei salvataggi attuali.",
                "Um backup das suas partidas atuais é criado antes da importação.",
                "インポート前に現在のセーブデータをバックアップします。", "가져오기 전에 현재 세이브를 백업합니다.",
                "导入前会备份当前存档。", "匯入前會備份目前的存檔。");
        put("SAVE MANAGEMENT", "GESTION DES SAUVEGARDES", "SPIELSTANDVERWALTUNG", "GESTIONE SALVATAGGI", "GERENCIAMENTO DE PARTIDAS", "セーブデータ管理", "세이브 관리", "存档管理", "存檔管理");
        put("Choose where to import your backup from. Your current saves will be backed up before importing.",
                "Choisissez la source de votre sauvegarde. Vos données actuelles seront sauvegardées avant l'importation.",
                "Wähle die Quelle deines Backups. Deine aktuellen Spielstände werden vorher gesichert.",
                "Scegli da dove importare il backup. I salvataggi attuali verranno copiati prima dell'importazione.",
                "Escolha de onde importar seu backup. Suas partidas atuais serão copiadas para um backup antes da importação.",
                "バックアップの読み込み元を選択してください。インポート前に現在のセーブデータを保存します。",
                "백업을 가져올 위치를 선택하세요. 가져오기 전에 현재 세이브를 백업합니다.",
                "选择备份来源。导入前会先备份当前存档。", "選擇備份來源。匯入前會先備份目前的存檔。");
        put("ZIP archive", "Archive ZIP", "ZIP-Archiv", "Archivio ZIP", "Arquivo ZIP", "ZIPアーカイブ", "ZIP 파일", "ZIP 压缩包", "ZIP 壓縮檔");
        put("Compressed backup • recommended for transfers", "Sauvegarde compressée • recommandé pour le transfert", "Komprimiertes Backup • empfohlen für Übertragungen", "Backup compresso • consigliato per i trasferimenti", "Backup compactado • recomendado para transferências", "圧縮バックアップ • 転送におすすめ", "압축 백업 • 전송에 권장", "压缩备份 • 推荐用于转移", "壓縮備份 • 建議用於轉移");
        put("Choose folder", "Choisir un dossier", "Ordner auswählen", "Scegli cartella", "Selecionar pasta", "フォルダーを選択", "폴더 선택", "选择文件夹", "選擇資料夾");
        put("Finds save files inside the selected folder", "Recherche les fichiers de sauvegarde dans le dossier sélectionné", "Sucht Spielstandsdateien im ausgewählten Ordner", "Cerca i file di salvataggio nella cartella selezionata", "Procura os arquivos de save dentro da pasta escolhida", "選択したフォルダー内のセーブファイルを検索します", "선택한 폴더 안에서 세이브 파일을 찾습니다", "在所选文件夹中查找存档文件", "在所選資料夾中尋找存檔檔案");

        // Controller mapping and on-screen control editor (0.6.0)
        put("Controller mapping",
                "Mappage de la manette",
                "Controller-Zuordnung",
                "Mappatura controller",
                "Mapeamento do controle",
                "コントローラー設定",
                "컨트롤러 매핑",
                "手柄映射",
                "控制器映射");
        put("Connected controllers",
                "Manettes connectées",
                "Verbundene Controller",
                "Controller collegati",
                "Controles conectados",
                "接続中のコントローラー",
                "연결된 컨트롤러",
                "已连接的手柄",
                "已連接的控制器");
        put("Live test",
                "Test en direct",
                "Live-Test",
                "Test in tempo reale",
                "Teste ao vivo",
                "ライブテスト",
                "실시간 테스트",
                "实时测试",
                "即時測試");
        put("Press a button or move a stick on your controller to see what it does.",
                "Appuyez sur un bouton ou bougez un stick pour voir son action.",
                "Drücke eine Taste oder bewege einen Stick, um die Funktion zu sehen.",
                "Premi un pulsante o muovi uno stick per vedere cosa fa.",
                "Aperte um botão ou mova um analógico para ver sua função.",
                "ボタンを押すかスティックを動かすと、動作を確認できます。",
                "버튼을 누르거나 스틱을 움직여 동작을 확인하세요.",
                "按下按钮或移动摇杆以查看其功能。",
                "按下按鈕或移動搖桿以查看其功能。");
        put("Use my mapping",
                "Utiliser mon mappage",
                "Meine Zuordnung verwenden",
                "Usa la mia mappatura",
                "Usar meu mapeamento",
                "自分の割り当てを使う",
                "내 매핑 사용",
                "使用我的映射",
                "使用我的映射");
        put("Deactivate it to play with another controller without losing your mapping.",
                "Désactivez-le pour jouer avec une autre manette sans perdre votre mappage.",
                "Deaktiviere es, um mit einem anderen Controller zu spielen, ohne deine Zuordnung zu verlieren.",
                "Disattivalo per usare un altro controller senza perdere la mappatura.",
                "Desative para jogar com outro controle sem perder seu mapeamento.",
                "無効にすると、割り当てを消さずに別のコントローラーで遊べます。",
                "끄면 매핑을 유지한 채 다른 컨트롤러로 플레이할 수 있습니다.",
                "关闭后可使用其他手柄，同时保留当前映射。",
                "關閉後可使用其他控制器，同時保留目前的映射。");
        put("Buttons",
                "Boutons",
                "Tasten",
                "Pulsanti",
                "Botões",
                "ボタン",
                "버튼",
                "按钮",
                "按鈕");
        put("Tap Set and press the button you want on the controller. Anything you leave unchanged keeps its default.",
                "Touchez Attribuer puis appuyez sur le bouton souhaité. Les autres conservent leur valeur par défaut.",
                "Tippe auf Festlegen und drücke die gewünschte Controller-Taste. Unveränderte Tasten behalten ihre Standardbelegung.",
                "Tocca Assegna e premi il pulsante desiderato. Gli altri mantengono l’impostazione predefinita.",
                "Toque em Atribuir e aperte o botão desejado. Os demais mantêm a configuração padrão.",
                "「設定」をタップして、割り当てたいボタンを押してください。変更しない項目は初期設定のままです。",
                "설정을 누른 뒤 원하는 컨트롤러 버튼을 누르세요. 변경하지 않은 항목은 기본값을 유지합니다.",
                "点击“设置”并按下要分配的手柄按钮。未更改的项目将保留默认设置。",
                "點選「設定」並按下要指派的控制器按鈕。未變更的項目會保留預設值。");
        put("Guided setup",
                "Configuration guidée",
                "Geführte Einrichtung",
                "Configurazione guidata",
                "Configuração guiada",
                "ガイド付き設定",
                "안내 설정",
                "引导设置",
                "引導設定");
        put("Sticks",
                "Sticks",
                "Sticks",
                "Levetta",
                "Analógicos",
                "スティック",
                "스틱",
                "摇杆",
                "搖桿");
        put("Tap Set and follow the steps. Only needed if a stick does not respond or moves in the wrong direction.",
                "Touchez Attribuer et suivez les étapes. Utile uniquement si un stick ne répond pas ou bouge dans le mauvais sens.",
                "Tippe auf Festlegen und folge den Schritten. Nur nötig, wenn ein Stick nicht reagiert oder sich falsch herum bewegt.",
                "Tocca Assegna e segui i passaggi. Serve solo se uno stick non risponde o si muove nella direzione sbagliata.",
                "Toque em Atribuir e siga as etapas. Só é necessário se um analógico não responder ou se mover na direção errada.",
                "「設定」をタップして手順に従ってください。スティックが反応しない、または逆方向に動く場合のみ必要です。",
                "설정을 누르고 단계를 따르세요. 스틱이 반응하지 않거나 반대 방향으로 움직일 때만 필요합니다.",
                "点击“设置”并按照步骤操作。仅在摇杆无响应或方向相反时需要设置。",
                "點選「設定」並依照步驟操作。只有搖桿沒有反應或方向相反時才需要設定。");
        put("Left stick",
                "Stick gauche",
                "Linker Stick",
                "Stick sinistro",
                "Analógico esquerdo",
                "左スティック",
                "왼쪽 스틱",
                "左摇杆",
                "左搖桿");
        put("Right stick",
                "Stick droit",
                "Rechter Stick",
                "Stick destro",
                "Analógico direito",
                "右スティック",
                "오른쪽 스틱",
                "右摇杆",
                "右搖桿");
        put("Restore defaults",
                "Restaurer les valeurs par défaut",
                "Standards wiederherstellen",
                "Ripristina predefiniti",
                "Restaurar padrões",
                "初期設定に戻す",
                "기본값 복원",
                "恢复默认设置",
                "還原預設值");
        put("Set",
                "Attribuer",
                "Festlegen",
                "Assegna",
                "Atribuir",
                "設定",
                "설정",
                "设置",
                "設定");
        put("Skip",
                "Ignorer",
                "Überspringen",
                "Salta",
                "Pular",
                "スキップ",
                "건너뛰기",
                "跳过",
                "略過");
        put("Default",
                "Par défaut",
                "Standard",
                "Predefinito",
                "Padrão",
                "初期設定",
                "기본값",
                "默认",
                "預設");
        put("Custom",
                "Personnalisé",
                "Benutzerdefiniert",
                "Personalizzato",
                "Personalizado",
                "カスタム",
                "사용자 지정",
                "自定义",
                "自訂");
        put("Not used by the game",
                "Non utilisé par le jeu",
                "Vom Spiel nicht verwendet",
                "Non usato dal gioco",
                "Não usado pelo jogo",
                "ゲームでは使用されません",
                "게임에서 사용하지 않음",
                "游戏未使用",
                "遊戲未使用");
        put("No controller detected. Connect it (USB / OTG adapter or Bluetooth) and press any button.",
                "Aucune manette détectée. Connectez-la (USB / adaptateur OTG ou Bluetooth), puis appuyez sur un bouton.",
                "Kein Controller erkannt. Verbinde ihn (USB / OTG-Adapter oder Bluetooth) und drücke eine Taste.",
                "Nessun controller rilevato. Collegalo (USB / adattatore OTG o Bluetooth) e premi un pulsante.",
                "Nenhum controle detectado. Conecte-o (USB / adaptador OTG ou Bluetooth) e aperte qualquer botão.",
                "コントローラーが見つかりません。USB／OTGアダプターまたはBluetoothで接続し、ボタンを押してください。",
                "컨트롤러가 감지되지 않았습니다. USB/OTG 어댑터 또는 Bluetooth로 연결한 뒤 아무 버튼이나 누르세요.",
                "未检测到手柄。请通过 USB／OTG 适配器或蓝牙连接，然后按任意按钮。",
                "未偵測到控制器。請透過 USB／OTG 轉接器或藍牙連接，然後按任意按鈕。");
        put("Step %d of %d",
                "Étape %d sur %d",
                "Schritt %d von %d",
                "Passaggio %d di %d",
                "Etapa %d de %d",
                "ステップ %d／%d",
                "%d단계 / 총 %d단계",
                "第 %d 步，共 %d 步",
                "第 %d 步，共 %d 步");
        put("Press the button for %s",
                "Appuyez sur le bouton pour %s",
                "Drücke die Taste für %s",
                "Premi il pulsante per %s",
                "Aperte o botão para %s",
                "%s に割り当てるボタンを押してください",
                "%s에 할당할 버튼을 누르세요",
                "按下要分配给 %s 的按钮",
                "按下要指派給 %s 的按鈕");
        put("Push the left stick to the right",
                "Poussez le stick gauche vers la droite",
                "Bewege den linken Stick nach rechts",
                "Sposta lo stick sinistro a destra",
                "Mova o analógico esquerdo para a direita",
                "左スティックを右に倒してください",
                "왼쪽 스틱을 오른쪽으로 움직이세요",
                "将左摇杆向右推",
                "將左搖桿向右推");
        put("Push the left stick up",
                "Poussez le stick gauche vers le haut",
                "Bewege den linken Stick nach oben",
                "Sposta lo stick sinistro verso l’alto",
                "Mova o analógico esquerdo para cima",
                "左スティックを上に倒してください",
                "왼쪽 스틱을 위로 움직이세요",
                "将左摇杆向上推",
                "將左搖桿向上推");
        put("Push the right stick to the right",
                "Poussez le stick droit vers la droite",
                "Bewege den rechten Stick nach rechts",
                "Sposta lo stick destro a destra",
                "Mova o analógico direito para a direita",
                "右スティックを右に倒してください",
                "오른쪽 스틱을 오른쪽으로 움직이세요",
                "将右摇杆向右推",
                "將右搖桿向右推");
        put("Push the right stick up",
                "Poussez le stick droit vers le haut",
                "Bewege den rechten Stick nach oben",
                "Sposta lo stick destro verso l’alto",
                "Mova o analógico direito para cima",
                "右スティックを上に倒してください",
                "오른쪽 스틱을 위로 움직이세요",
                "将右摇杆向上推",
                "將右搖桿向上推");
        put("Push it all the way, then let go.",
                "Poussez-le jusqu’au bout, puis relâchez.",
                "Bewege ihn ganz bis zum Anschlag und lass dann los.",
                "Spostalo fino in fondo, poi rilascialo.",
                "Leve até o fim e solte.",
                "スティックを端まで倒してから離してください。",
                "끝까지 움직인 다음 놓으세요.",
                "将摇杆推到底，然后松开。",
                "將搖桿推到底，然後放開。");
        put("Controls saved",
                "Commandes enregistrées",
                "Steuerung gespeichert",
                "Controlli salvati",
                "Controles salvos",
                "操作を保存しました",
                "컨트롤 저장됨",
                "控制已保存",
                "控制已儲存");
        put("Could not write config.txt",
                "Impossible d’écrire config.txt",
                "config.txt konnte nicht geschrieben werden",
                "Impossibile scrivere config.txt",
                "Não foi possível gravar config.txt",
                "config.txtを書き込めませんでした",
                "config.txt를 쓸 수 없습니다",
                "无法写入 config.txt",
                "無法寫入 config.txt");
        put("You will lose all custom buttons and stick mappings.",
                "Tous les boutons et axes personnalisés seront supprimés.",
                "Alle benutzerdefinierten Tasten- und Stick-Zuordnungen gehen verloren.",
                "Perderai tutte le personalizzazioni di pulsanti e stick.",
                "Você perderá todas as personalizações de botões e analógicos.",
                "カスタムボタンとスティックの割り当てがすべて削除されます。",
                "사용자 지정 버튼 및 스틱 매핑이 모두 삭제됩니다.",
                "所有自定义按钮和摇杆映射都将丢失。",
                "所有自訂按鈕和搖桿映射都將遺失。");
        put("Drag the controls where you want them.\nThe d-pad and A B X Y move together. Red: they touch.",
                "Faites glisser les commandes où vous le souhaitez.\nLa croix et A B X Y se déplacent ensemble. En rouge : elles se chevauchent.",
                "Ziehe die Bedienelemente an die gewünschte Stelle.\nSteuerkreuz und A B X Y bewegen sich gemeinsam. Rot bedeutet: Sie berühren sich.",
                "Trascina i controlli dove preferisci.\nLa croce direzionale e A B X Y si spostano insieme. Rosso: si toccano.",
                "Arraste os controles para onde quiser.\nA cruz direcional e A B X Y se movem juntos. Vermelho: estão se tocando.",
                "操作ボタンを好きな位置にドラッグしてください。\n十字キーと A B X Y は一緒に動きます。赤色は接触している状態です。",
                "원하는 위치로 컨트롤을 드래그하세요.\n방향키와 A B X Y는 함께 이동합니다. 빨간색은 서로 닿았다는 뜻입니다.",
                "将控件拖动到所需位置。\n方向键与 A B X Y 会一起移动。红色表示它们相互接触。",
                "將控制項拖曳到想要的位置。\n方向鍵與 A B X Y 會一起移動。紅色表示它們彼此接觸。");
        put("Confirm",
                "Confirmer",
                "Bestätigen",
                "Conferma",
                "Confirmar",
                "決定",
                "확인",
                "确认",
                "確認");
        put("Back",
                "Retour",
                "Zurück",
                "Indietro",
                "Voltar",
                "戻る",
                "뒤로",
                "返回",
                "返回");
        put("Left stick click",
                "Clic du stick gauche",
                "Linken Stick drücken",
                "Click stick sinistro",
                "Clique do analógico esquerdo",
                "左スティック押し込み",
                "왼쪽 스틱 클릭",
                "按下左摇杆",
                "按下左搖桿");
        put("Right stick click",
                "Clic du stick droit",
                "Rechten Stick drücken",
                "Click stick destro",
                "Clique do analógico direito",
                "右スティック押し込み",
                "오른쪽 스틱 클릭",
                "按下右摇杆",
                "按下右搖桿");
        put("D-pad up",
                "Croix haut",
                "Steuerkreuz oben",
                "Croce su",
                "Direcional para cima",
                "十字キー上",
                "십자키 위",
                "方向键上",
                "方向鍵上");
        put("D-pad down",
                "Croix bas",
                "Steuerkreuz unten",
                "Croce giù",
                "Direcional para baixo",
                "十字キー下",
                "십자키 아래",
                "方向键下",
                "方向鍵下");
        put("D-pad left",
                "Croix gauche",
                "Steuerkreuz links",
                "Croce sinistra",
                "Direcional para a esquerda",
                "十字キー左",
                "십자키 왼쪽",
                "方向键左",
                "方向鍵左");
        put("D-pad right",
                "Croix droite",
                "Steuerkreuz rechts",
                "Croce destra",
                "Direcional para a direita",
                "十字キー右",
                "십자키 오른쪽",
                "方向键右",
                "方向鍵右");

        // Quit confirmation (GameActivity)
        put("Quit the game?", "Quitter le jeu ?", "Spiel beenden?", "Uscire dal gioco?", "Sair do jogo?",
                "ゲームを終了しますか？", "게임을 종료할까요?", "退出游戏？", "結束遊戲？");
        put("You will go back to the home screen.", "Vous reviendrez à l'écran d'accueil.",
                "Du kehrst zum Startbildschirm zurück.", "Tornerai alla schermata iniziale.",
                "Você voltará para a tela inicial.", "ホーム画面に戻ります。", "홈 화면으로 돌아갑니다.",
                "将返回主界面。", "將返回主畫面。");
        put("Yes", "Oui", "Ja", "Sì", "Sim", "はい", "예", "是", "是");
        put("No", "Non", "Nein", "No", "Não", "いいえ", "아니요", "否", "否");
        // Steam (Launcher, SteamLoginActivity)
        put("Your friends see you in Persona 3 Portable while you play. You need to own the game on Steam. Offline play works the same.", "Vos amis vous voient dans Persona 3 Portable pendant que vous jouez. Vous devez posséder le jeu sur Steam. Le jeu hors ligne fonctionne pareil.", "Deine Freunde sehen dich in Persona 3 Portable, während du spielst. Du musst das Spiel auf Steam besitzen. Offline spielst du wie gewohnt.", "I tuoi amici ti vedono in Persona 3 Portable mentre giochi. Devi possedere il gioco su Steam. Offline si gioca come sempre.", "Seus amigos veem você em Persona 3 Portable enquanto joga. É preciso ter o jogo na Steam. Offline o jogo funciona igual.", "プレイ中、フレンドに「Persona 3 Portable」をプレイ中と表示されます。Steamでゲームを所有している必要があります。オフラインでも同じように遊べます。", "플레이하는 동안 친구에게 Persona 3 Portable 플레이 중으로 표시됩니다. Steam에서 게임을 소유하고 있어야 합니다. 오프라인에서도 똑같이 플레이할 수 있습니다.", "游玩时，好友会看到你正在玩 Persona 3 Portable。你需要在 Steam 上拥有该游戏。离线时照常游玩。", "遊玩時，好友會看到你正在玩 Persona 3 Portable。你需要在 Steam 上擁有該遊戲。離線時照常遊玩。");
        put("Your Steam login expired: log in again.", "Votre session Steam a expiré : reconnectez-vous.", "Deine Steam-Anmeldung ist abgelaufen: Melde dich erneut an.", "L'accesso a Steam è scaduto: accedi di nuovo.", "Seu login da Steam expirou: entre novamente.", "Steamのログイン期限が切れました。もう一度ログインしてください。", "Steam 로그인이 만료되었습니다. 다시 로그인하세요.", "Steam 登录已过期，请重新登录。", "Steam 登入已過期，請重新登入。");
        put("Logged in as %s", "Connecté : %s", "Angemeldet als %s", "Accesso eseguito: %s", "Conectado como %s", "ログイン中：%s", "로그인됨: %s", "已登录：%s", "已登入：%s");
        put("Not logged in", "Non connecté", "Nicht angemeldet", "Accesso non eseguito", "Não conectado", "ログインしていません", "로그인하지 않음", "未登录", "未登入");
        put("Log in", "Se connecter", "Anmelden", "Accedi", "Entrar", "ログイン", "로그인", "登录", "登入");
        put("Log out", "Se déconnecter", "Abmelden", "Esci", "Sair", "ログアウト", "로그아웃", "退出登录", "登出");
        put("Log in to Steam", "Connexion à Steam", "Bei Steam anmelden", "Accedi a Steam", "Entrar na Steam", "Steamにログイン", "Steam 로그인", "登录 Steam", "登入 Steam");
        put("Your password is sent encrypted to Steam and is not stored. Only the access token Steam gives is stored, encrypted.", "Votre mot de passe est envoyé chiffré à Steam et n'est pas conservé. Seul le jeton d'accès fourni par Steam est conservé, chiffré.", "Dein Passwort wird verschlüsselt an Steam gesendet und nicht gespeichert. Nur das Zugriffstoken von Steam wird verschlüsselt gespeichert.", "La password viene inviata cifrata a Steam e non viene salvata. Viene salvato, cifrato, solo il token di accesso fornito da Steam.", "Sua senha é enviada criptografada à Steam e não é salva. Só o token de acesso fornecido pela Steam é salvo, criptografado.", "パスワードは暗号化してSteamに送信され、保存されません。Steamから受け取るアクセストークンだけを暗号化して保存します。", "비밀번호는 암호화되어 Steam으로 전송되며 저장되지 않습니다. Steam이 제공한 액세스 토큰만 암호화하여 저장합니다.", "密码会加密发送给 Steam，不会保存。仅加密保存 Steam 提供的访问令牌。", "密碼會加密傳送給 Steam，不會儲存。僅加密儲存 Steam 提供的存取權杖。");
        put("Steam account name", "Nom de compte Steam", "Steam-Accountname", "Nome account di Steam", "Nome da conta Steam", "Steamアカウント名", "Steam 계정 이름", "Steam 帐户名称", "Steam 帳戶名稱");
        put("Password", "Mot de passe", "Passwort", "Password", "Senha", "パスワード", "비밀번호", "密码", "密碼");
        put("Steam Guard code", "Code Steam Guard", "Steam-Guard-Code", "Codice di Steam Guard", "Código do Steam Guard", "Steamガードコード", "Steam Guard 코드", "Steam 令牌验证码", "Steam Guard 代碼");
        put("Enter your account name and password.", "Saisissez votre nom de compte et votre mot de passe.", "Gib deinen Accountnamen und dein Passwort ein.", "Inserisci il nome account e la password.", "Digite o nome da conta e a senha.", "アカウント名とパスワードを入力してください。", "계정 이름과 비밀번호를 입력하세요.", "请输入帐户名称和密码。", "請輸入帳戶名稱和密碼。");
        put("Connecting to Steam…", "Connexion à Steam…", "Verbindung mit Steam…", "Connessione a Steam…", "Conectando à Steam…", "Steamに接続中…", "Steam에 연결 중…", "正在连接 Steam…", "正在連線至 Steam…");
        put("The session could not be stored on this device.", "La session n'a pas pu être enregistrée sur cet appareil.", "Die Anmeldung konnte auf diesem Gerät nicht gespeichert werden.", "Impossibile salvare la sessione su questo dispositivo.", "Não foi possível salvar a sessão neste dispositivo.", "この端末にセッションを保存できませんでした。", "이 기기에 세션을 저장할 수 없습니다.", "无法在此设备上保存会话。", "無法在此裝置上儲存工作階段。");
        put("Could not connect to Steam. Check your connection and try again.", "Connexion à Steam impossible. Vérifiez votre connexion et réessayez.", "Keine Verbindung zu Steam. Prüfe deine Verbindung und versuche es erneut.", "Impossibile connettersi a Steam. Controlla la connessione e riprova.", "Não foi possível conectar à Steam. Verifique sua conexão e tente de novo.", "Steamに接続できませんでした。接続を確認してもう一度お試しください。", "Steam에 연결할 수 없습니다. 연결을 확인하고 다시 시도하세요.", "无法连接 Steam。请检查网络后重试。", "無法連線至 Steam。請檢查網路後重試。");
        put("Wrong account name or password.", "Nom de compte ou mot de passe incorrect.", "Falscher Accountname oder falsches Passwort.", "Nome account o password errati.", "Nome da conta ou senha incorretos.", "アカウント名またはパスワードが違います。", "계정 이름 또는 비밀번호가 올바르지 않습니다.", "帐户名称或密码错误。", "帳戶名稱或密碼錯誤。");
        put("Too many attempts. Wait a while and try again.", "Trop de tentatives. Attendez un peu et réessayez.", "Zu viele Versuche. Warte eine Weile und versuche es erneut.", "Troppi tentativi. Attendi un po' e riprova.", "Tentativas demais. Espere um pouco e tente de novo.", "試行回数が多すぎます。しばらくしてからお試しください。", "시도 횟수가 너무 많습니다. 잠시 후 다시 시도하세요.", "尝试次数过多，请稍后再试。", "嘗試次數過多，請稍後再試。");
        put("The login expired. Try again.", "La connexion a expiré. Réessayez.", "Die Anmeldung ist abgelaufen. Versuche es erneut.", "L'accesso è scaduto. Riprova.", "O login expirou. Tente de novo.", "ログインの期限が切れました。もう一度お試しください。", "로그인이 만료되었습니다. 다시 시도하세요.", "登录已过期，请重试。", "登入已過期，請重試。");
        put("Steam refused the login (error %d).", "Steam a refusé la connexion (erreur %d).", "Steam hat die Anmeldung abgelehnt (Fehler %d).", "Steam ha rifiutato l'accesso (errore %d).", "A Steam recusou o login (erro %d).", "Steamがログインを拒否しました（エラー %d）。", "Steam이 로그인을 거부했습니다(오류 %d).", "Steam 拒绝了登录（错误 %d）。", "Steam 拒絕了登入（錯誤 %d）。");
        put("Send code", "Envoyer le code", "Code senden", "Invia codice", "Enviar código", "コードを送信", "코드 보내기", "提交验证码", "送出代碼");
        put("Checking…", "Vérification…", "Wird geprüft…", "Verifica in corso…", "Verificando…", "確認中…", "확인 중…", "正在验证…", "正在驗證…");
        put("Approve the login in the Steam app, then come back here.", "Approuvez la connexion dans l'application Steam, puis revenez ici.", "Bestätige die Anmeldung in der Steam-App und komm dann hierher zurück.", "Approva l'accesso nell'app di Steam, poi torna qui.", "Aprove o login no app da Steam e volte aqui.", "Steamアプリでログインを承認し、ここに戻ってください。", "Steam 앱에서 로그인을 승인한 후 여기로 돌아오세요.", "请在 Steam 应用中批准登录，然后返回此处。", "請在 Steam 應用程式中核准登入，然後返回此處。");
        put("You can also type the Steam Guard code.", "Vous pouvez aussi saisir le code Steam Guard.", "Du kannst auch den Steam-Guard-Code eingeben.", "Puoi anche inserire il codice di Steam Guard.", "Você também pode digitar o código do Steam Guard.", "Steamガードコードを入力することもできます。", "Steam Guard 코드를 입력해도 됩니다.", "也可以输入 Steam 令牌验证码。", "也可以輸入 Steam Guard 代碼。");
        put("Enter the code Steam sent you by e-mail.", "Saisissez le code que Steam vous a envoyé par e-mail.", "Gib den Code ein, den Steam dir per E-Mail geschickt hat.", "Inserisci il codice che Steam ti ha inviato via e-mail.", "Digite o código que a Steam enviou por e-mail.", "Steamからメールで届いたコードを入力してください。", "Steam이 이메일로 보낸 코드를 입력하세요.", "请输入 Steam 通过电子邮件发送的验证码。", "請輸入 Steam 透過電子郵件寄送的代碼。");
        put("Enter the code from the Steam app.", "Saisissez le code de l'application Steam.", "Gib den Code aus der Steam-App ein.", "Inserisci il codice dell'app di Steam.", "Digite o código do app da Steam.", "Steamアプリのコードを入力してください。", "Steam 앱의 코드를 입력하세요.", "请输入 Steam 应用中的验证码。", "請輸入 Steam 應用程式中的代碼。");
        put("That code is wrong. Try again.", "Ce code est incorrect. Réessayez.", "Der Code ist falsch. Versuche es erneut.", "Il codice è errato. Riprova.", "Código incorreto. Tente de novo.", "コードが違います。もう一度お試しください。", "코드가 올바르지 않습니다. 다시 시도하세요.", "验证码错误，请重试。", "代碼錯誤，請重試。");
        // Steam achievements (Launcher, AchievementsActivity, GameActivity)
        put("Steam achievements", "Succès Steam", "Steam-Errungenschaften", "Achievement di Steam", "Conquistas da Steam", "Steamの実績", "Steam 도전 과제", "Steam 成就", "Steam 成就");
        put("Changes are made on your real Steam profile, and your friends may see them.", "Les modifications sont faites sur votre vrai profil Steam et vos amis peuvent les voir.", "Änderungen betreffen dein echtes Steam-Profil und können von deinen Freunden gesehen werden.", "Le modifiche vengono fatte sul tuo vero profilo Steam e i tuoi amici possono vederle.", "As mudanças são feitas no seu perfil real da Steam e seus amigos podem vê-las.", "変更は実際のSteamプロフィールに反映され、フレンドに見られる場合があります。", "변경 사항은 실제 Steam 프로필에 적용되며 친구가 볼 수 있습니다.", "更改会作用于您真实的 Steam 个人资料，好友可能会看到。", "變更會套用到您真實的 Steam 個人檔案，好友可能會看到。");
        put("Refresh", "Actualiser", "Aktualisieren", "Aggiorna", "Atualizar", "更新", "새로 고침", "刷新", "重新整理");
        put("Loading achievements…", "Chargement des succès…", "Errungenschaften werden geladen…", "Caricamento degli achievement…", "Carregando conquistas…", "実績を読み込み中…", "도전 과제 불러오는 중…", "正在加载成就…", "正在載入成就…");
        put("Sending to Steam…", "Envoi à Steam…", "Wird an Steam gesendet…", "Invio a Steam…", "Enviando à Steam…", "Steamに送信中…", "Steam으로 보내는 중…", "正在发送到 Steam…", "正在傳送至 Steam…");
        put("Steam did not accept the request (error %d).", "Steam n'a pas accepté la demande (erreur %d).", "Steam hat die Anfrage nicht angenommen (Fehler %d).", "Steam non ha accettato la richiesta (errore %d).", "A Steam não aceitou o pedido (erro %d).", "Steamがリクエストを受け付けませんでした（エラー %d）。", "Steam이 요청을 받아들이지 않았습니다(오류 %d).", "Steam 未接受请求（错误 %d）。", "Steam 未接受要求（錯誤 %d）。");
        put("Steam gave no achievements for this game.", "Steam n'a fourni aucun succès pour ce jeu.", "Steam hat für dieses Spiel keine Errungenschaften geliefert.", "Steam non ha fornito achievement per questo gioco.", "A Steam não informou conquistas para este jogo.", "このゲームの実績をSteamから取得できませんでした。", "Steam에서 이 게임의 도전 과제를 받지 못했습니다.", "Steam 未提供此游戏的成就。", "Steam 未提供此遊戲的成就。");
        put("%d of %d unlocked", "%d sur %d débloqués", "%d von %d freigeschaltet", "%d di %d sbloccati", "%d de %d desbloqueadas", "%d / %d 解除済み", "%d / %d 달성", "已解锁 %d / %d", "已解鎖 %d / %d");
        put("Steam reserves some achievements for the game's servers: they cannot be changed here.", "Steam réserve certains succès aux serveurs du jeu : ils ne peuvent pas être modifiés ici.", "Steam behält einige Errungenschaften den Spielservern vor: Sie können hier nicht geändert werden.", "Steam riserva alcuni achievement ai server del gioco: qui non si possono modificare.", "A Steam reserva algumas conquistas aos servidores do jogo: elas não podem ser alteradas aqui.", "一部の実績はゲームのサーバー専用のため、ここでは変更できません。", "일부 도전 과제는 게임 서버만 변경할 수 있어 여기서 바꿀 수 없습니다.", "部分成就仅限游戏服务器更改，无法在此修改。", "部分成就僅限遊戲伺服器變更，無法在此修改。");
        put("Hidden: tap to see the description (it may give away the story).", "Caché : touchez pour voir la description (elle peut révéler l'histoire).", "Versteckt: Tippe, um die Beschreibung zu sehen (sie kann die Handlung verraten).", "Nascosto: tocca per vedere la descrizione (può rivelare la storia).", "Oculta: toque para ver a descrição (pode revelar a história).", "非公開：タップすると説明を表示します（ネタバレの可能性があります）。", "숨김: 탭하면 설명이 표시됩니다(스토리가 노출될 수 있음).", "隐藏：点按查看说明（可能剧透）。", "隱藏：點按查看說明（可能劇透）。");
        put("Steam does not give this achievement's description.", "Steam ne donne pas la description de ce succès.", "Steam liefert keine Beschreibung dieser Errungenschaft.", "Steam non fornisce la descrizione di questo achievement.", "A Steam não informa a descrição desta conquista.", "この実績の説明はSteamから提供されていません。", "Steam에서 이 도전 과제의 설명을 제공하지 않습니다.", "Steam 未提供此成就的说明。", "Steam 未提供此成就的說明。");
        put("Remove", "Retirer", "Entfernen", "Rimuovi", "Remover", "取り消す", "제거", "移除", "移除");
        put("Unlock", "Débloquer", "Freischalten", "Sblocca", "Desbloquear", "解除する", "잠금 해제", "解锁", "解鎖");
        put("Remove “%s”?", "Retirer « %s » ?", "„%s“ entfernen?", "Rimuovere “%s”?", "Remover “%s”?", "「%s」を取り消しますか？", "“%s”을(를) 제거할까요?", "移除“%s”？", "移除「%s」？");
        put("Unlock “%s”?", "Débloquer « %s » ?", "„%s“ freischalten?", "Sbloccare “%s”?", "Desbloquear “%s”?", "「%s」を解除しますか？", "“%s”의 잠금을 해제할까요?", "解锁“%s”？", "解鎖「%s」？");
        put("It will be removed from your Steam profile. If you get it again it will have a new date: the current one is lost.", "Il sera retiré de votre profil Steam. Si vous l'obtenez à nouveau, il aura une nouvelle date : l'actuelle est perdue.", "Sie wird aus deinem Steam-Profil entfernt. Erhältst du sie erneut, bekommt sie ein neues Datum: Das jetzige geht verloren.", "Verrà rimosso dal tuo profilo Steam. Se lo ottieni di nuovo avrà una nuova data: quella attuale va persa.", "Ela será removida do seu perfil da Steam. Se você a conseguir de novo, terá outra data: a atual será perdida.", "Steamプロフィールから取り消されます。再び獲得すると新しい日付になり、現在の日付は失われます。", "Steam 프로필에서 제거됩니다. 다시 달성하면 새 날짜로 표시되고 현재 날짜는 사라집니다.", "它将从您的 Steam 个人资料中移除。再次获得时会显示新日期，当前日期将丢失。", "它將從您的 Steam 個人檔案中移除。再次獲得時會顯示新日期，目前的日期將會遺失。");
        put("It will appear on your Steam profile with today's date.", "Il apparaîtra sur votre profil Steam avec la date du jour.", "Sie erscheint mit dem heutigen Datum in deinem Steam-Profil.", "Apparirà sul tuo profilo Steam con la data di oggi.", "Ela aparecerá no seu perfil da Steam com a data de hoje.", "今日の日付でSteamプロフィールに表示されます。", "오늘 날짜로 Steam 프로필에 표시됩니다.", "它将以今天的日期显示在您的 Steam 个人资料中。", "它將以今天的日期顯示在您的 Steam 個人檔案中。");
        put("Achievement unlocked: %s", "Succès débloqué : %s", "Errungenschaft freigeschaltet: %s", "Achievement sbloccato: %s", "Conquista desbloqueada: %s", "実績を解除しました：%s", "도전 과제 달성: %s", "已解锁成就：%s", "已解鎖成就：%s");
        put("Test: “%s” would unlock now", "Test : « %s » serait débloqué maintenant", "Test: „%s“ würde jetzt freigeschaltet", "Test: “%s” verrebbe sbloccato ora", "Teste: “%s” seria desbloqueada agora", "テスト：「%s」が解除される場面です", "테스트: 지금 “%s” 달성", "测试：此时将解锁“%s”", "測試：此時將解鎖「%s」");
        put("Achievements", "Succès", "Errungenschaften", "Achievement", "Conquistas", "実績", "도전 과제", "成就", "成就");
        put("Achievements: %s", "Succès : %s", "Errungenschaften: %s", "Achievement: %s", "Conquistas: %s", "実績：%s", "도전 과제: %s", "成就：%s", "成就：%s");

    }
}
