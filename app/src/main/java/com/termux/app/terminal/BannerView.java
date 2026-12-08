package com.termux.app.terminal;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Fixed rainbow banner above the terminal. Big letters are drawn as blocks, so no font is needed. */
public class BannerView extends View {

    private static final String LINE_ONE = "10X HASAN";
    private static final String LINE_TWO = "OFFICIAL";
    private static final String SUBTITLE = "DEVELOPER HASAN OFFICIAL";

    private static final String LETTERS = "10XHASNOFICL";
    private static final String[][] GLYPHS = {
        {"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."}, // 1
        {".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."}, // 0
        {"#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"}, // X
        {"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}, // H
        {".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}, // A
        {".####", "#....", "#....", ".###.", "....#", "....#", "####."}, // S
        {"#...#", "##..#", "##..#", "#.#.#", "#..##", "#..##", "#...#"}, // N
        {".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."}, // O
        {"#####", "#....", "#....", "####.", "#....", "#....", "#...."}, // F
        {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"}, // I
        {".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."}, // C
        {"#....", "#....", "#....", "#....", "#....", "#....", "#####"}  // L
    };

    private static final int[] RAINBOW = {
        0xFFFF3B30, 0xFFFF9500, 0xFFFFE600, 0xFF34E04A, 0xFF00D5FF, 0xFF4D7CFF, 0xFFD85BFF
    };

    private static final String AUTORUN =
        "#!/usr/bin/env python3\n" +
        "\"\"\"Run a .py or .sh file. Install what is missing, clear the screen, run again.\"\"\"\n" +
        "import os\n" +
        "import re\n" +
        "import subprocess\n" +
        "import sys\n" +
        "\n" +
        "# import name -> install command. Only well known packages install without asking.\n" +
        "PIP = {\n" +
        "    \"requests\": \"requests\", \"bs4\": \"beautifulsoup4\", \"colorama\": \"colorama\",\n" +
        "    \"termcolor\": \"termcolor\", \"rich\": \"rich\", \"pyfiglet\": \"pyfiglet\", \"tqdm\": \"tqdm\",\n" +
        "    \"flask\": \"flask\", \"telebot\": \"pyTelegramBotAPI\", \"telegram\": \"python-telegram-bot\",\n" +
        "    \"telethon\": \"telethon\", \"yaml\": \"pyyaml\", \"dotenv\": \"python-dotenv\",\n" +
        "    \"dateutil\": \"python-dateutil\", \"pytz\": \"pytz\", \"qrcode\": \"qrcode\",\n" +
        "    \"jwt\": \"PyJWT\", \"serial\": \"pyserial\", \"socks\": \"PySocks\", \"httpx\": \"httpx\", \"tabulate\": \"tabulate\",\n" +
        "}\n" +
        "PKG_MODULES = {\"PIL\": \"python-pillow\", \"numpy\": \"python-numpy\",\n" +
        "               \"lxml\": \"python-lxml\", \"cryptography\": \"python-cryptography\"}\n" +
        "COMMANDS = {name: name for name in\n" +
        "            \"git nano wget curl php ruby ffmpeg zip unzip jq figlet toilet vim tree clang make\".split()}\n" +
        "COMMANDS.update({\"node\": \"nodejs\", \"npm\": \"nodejs\", \"gcc\": \"clang\", \"pip\": \"python-pip\"})\n" +
        "\n" +
        "\n" +
        "def yes(question):\n" +
        "    try:\n" +
        "        return input(question + \" [y/N]: \").strip().lower() == \"y\"\n" +
        "    except (EOFError, KeyboardInterrupt):\n" +
        "        return False\n" +
        "\n" +
        "\n" +
        "def call(command):\n" +
        "    print(\"\\n>>> Installing: \" + \" \".join(command[-1:]), flush=True)\n" +
        "    try:\n" +
        "        return subprocess.call(command) == 0\n" +
        "    except OSError as error:\n" +
        "        print(error)\n" +
        "        return False\n" +
        "\n" +
        "\n" +
        "def install_module(name):\n" +
        "    if name in PKG_MODULES:\n" +
        "        return call([\"pkg\", \"install\", \"-y\", PKG_MODULES[name]])\n" +
        "    package = PIP.get(name)\n" +
        "    if package is None:\n" +
        "        print(\"\\n'%s' is not in the safe list. A wrong package can steal data.\" % name)\n" +
        "        if not yes(\"Install '%s' anyway?\" % name):\n" +
        "            return False\n" +
        "        package = name\n" +
        "    has_pip = subprocess.call([sys.executable, \"-m\", \"pip\", \"--version\"],\n" +
        "                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL) == 0\n" +
        "    if not has_pip and not call([\"pkg\", \"install\", \"-y\", \"python-pip\"]):\n" +
        "        return False\n" +
        "    return call([sys.executable, \"-m\", \"pip\", \"install\", package])\n" +
        "\n" +
        "\n" +
        "def install_command(name):\n" +
        "    package = COMMANDS.get(name)\n" +
        "    if package is None:\n" +
        "        if not yes(\"\\nCommand '%s' is missing. Try 'pkg install %s'?\" % (name, name)):\n" +
        "            return False\n" +
        "        package = name\n" +
        "    return call([\"pkg\", \"install\", \"-y\", package])\n" +
        "\n" +
        "\n" +
        "def run_once(command):\n" +
        "    \"\"\"Run and show everything live, keeping the end of the error text.\"\"\"\n" +
        "    process = subprocess.Popen(command, stderr=subprocess.PIPE)\n" +
        "    tail = b\"\"\n" +
        "    while True:\n" +
        "        chunk = os.read(process.stderr.fileno(), 4096)\n" +
        "        if not chunk:\n" +
        "            break\n" +
        "        sys.stderr.buffer.write(chunk)\n" +
        "        sys.stderr.flush()\n" +
        "        tail = (tail + chunk)[-8000:]\n" +
        "    return process.wait(), tail.decode(\"utf-8\", \"replace\")\n" +
        "\n" +
        "\n" +
        "def main(args):\n" +
        "    if not args:\n" +
        "        print(\"Use: run file.py\")\n" +
        "        return 2\n" +
        "    path = os.path.abspath(args[0])\n" +
        "    extension = os.path.splitext(path)[1].lower()\n" +
        "    program = {\".py\": sys.executable, \".sh\": \"bash\"}.get(extension)\n" +
        "    if program is None:\n" +
        "        print(\"Copied only (not a .py or .sh file)\")\n" +
        "        return 0\n" +
        "    tried = set()\n" +
        "    while True:\n" +
        "        print(\"----- Running -----\", flush=True)\n" +
        "        code, errors = run_once([program, path] + args[1:])\n" +
        "        module = re.search(r\"ModuleNotFoundError: No module named '([A-Za-z0-9_]+)\", errors)\n" +
        "        command = re.search(r\"line \\d+: ([A-Za-z0-9_.+-]+): command not found\", errors)\n" +
        "        if extension == \".py\" and code != 0 and module:\n" +
        "            name, install = module.group(1), install_module\n" +
        "        elif extension == \".sh\" and command:\n" +
        "            name, install = command.group(1), install_command\n" +
        "        else:\n" +
        "            return code\n" +
        "        if name in tried:\n" +
        "            return code\n" +
        "        tried.add(name)\n" +
        "        if not install(name):\n" +
        "            print(\"\\nNot installed: \" + name)\n" +
        "            return code\n" +
        "        print(\"\\nInstalled. Running again...\", flush=True)\n" +
        "        subprocess.call(\"sleep 2; clear\", shell=True)\n" +
        "\n" +
        "\n" +
        "if __name__ == \"__main__\":\n" +
        "    try:\n" +
        "        sys.exit(main(sys.argv[1:]))\n" +
        "    except KeyboardInterrupt:\n" +
        "        print(\"\\nStopped\")\n" +
        "        sys.exit(130)\n";

    private static final String PICKER =
        "#!/usr/bin/env python3\n" +
        "\"\"\"ট্যাপ করে ফোনের ফাইল বেছে Termux-এর বর্তমান ফোল্ডারে কপি করো।\"\"\"\n" +
        "import curses\n" +
        "import filecmp\n" +
        "import locale\n" +
        "import os\n" +
        "import shutil\n" +
        "import subprocess\n" +
        "import sys\n" +
        "\n" +
        "ROOT = os.path.expanduser(\"~/storage/shared\")\n" +
        "\n" +
        "\n" +
        "def listing(folder):\n" +
        "    try:\n" +
        "        names = os.listdir(folder)\n" +
        "    except OSError:\n" +
        "        return [\"..\"]\n" +
        "    names = [n for n in names if not n.startswith(\".\")]\n" +
        "    names.sort(key=lambda n: (not os.path.isdir(os.path.join(folder, n)), n.lower()))\n" +
        "    return [\"..\"] + names\n" +
        "\n" +
        "\n" +
        "def free_name(dest, name):\n" +
        "    \"\"\"আগের কোনো ফাইল যেন মুছে না যায়।\"\"\"\n" +
        "    base, ext = os.path.splitext(name)\n" +
        "    path = os.path.join(dest, name)\n" +
        "    n = 1\n" +
        "    while os.path.lexists(path):\n" +
        "        path = os.path.join(dest, \"%s_%d%s\" % (base, n, ext))\n" +
        "        n += 1\n" +
        "    return path\n" +
        "\n" +
        "\n" +
        "def run(path):\n" +
        "    \"\"\".py and .sh files run right away; missing things get installed.\"\"\"\n" +
        "    helper = os.path.join(os.path.dirname(os.path.abspath(__file__)), \"autorun.py\")\n" +
        "    try:\n" +
        "        subprocess.call([sys.executable, helper, path])\n" +
        "    except KeyboardInterrupt:\n" +
        "        print(\"\\nStopped\")\n" +
        "\n" +
        "\n" +
        "def put(screen, y, text, style=0):\n" +
        "    height, width = screen.getmaxyx()\n" +
        "    try:\n" +
        "        screen.addnstr(y, 0, text, width - 1, style)\n" +
        "    except curses.error:\n" +
        "        pass\n" +
        "\n" +
        "\n" +
        "def browse(screen):\n" +
        "    try:\n" +
        "        curses.curs_set(0)\n" +
        "    except curses.error:\n" +
        "        pass\n" +
        "    curses.mousemask(curses.ALL_MOUSE_EVENTS)\n" +
        "    curses.mouseinterval(0)\n" +
        "    wheel_down = getattr(curses, \"BUTTON5_PRESSED\", 0x200000)\n" +
        "    folder, items, top, sel = ROOT, listing(ROOT), 0, 0\n" +
        "    typed = \"\"\n" +
        "\n" +
        "    while True:\n" +
        "        height = screen.getmaxyx()[0]\n" +
        "        rows = max(1, height - 2)\n" +
        "        screen.erase()\n" +
        "        put(screen, 0, \"[X Close]  \" + folder.replace(ROOT, \"Phone\", 1), curses.A_REVERSE)\n" +
        "        for i, name in enumerate(items[top:top + rows]):\n" +
        "            is_dir = os.path.isdir(os.path.join(folder, name))\n" +
        "            number = top + i  # \"..\" is 0\n" +
        "            text = \"%3d. %s%s\" % (number, name, \"/\" if is_dir and name != \"..\" else \"\")\n" +
        "            put(screen, i + 1, text, curses.A_REVERSE if top + i == sel else 0)\n" +
        "        put(screen, height - 1, \"Number: %s  (Enter = open)\" % typed if typed else \"Tap or type number   q = quit\")\n" +
        "        screen.refresh()\n" +
        "\n" +
        "        key = screen.getch()\n" +
        "        chosen = None\n" +
        "        if key in (ord(\"q\"), 27):\n" +
        "            return None\n" +
        "        elif ord(\"0\") <= key <= ord(\"9\"):\n" +
        "            typed = (typed + chr(key))[-5:]\n" +
        "        elif key in (curses.KEY_BACKSPACE, 127, 8):\n" +
        "            typed = typed[:-1]\n" +
        "        elif typed and key in (10, 13, curses.KEY_ENTER):\n" +
        "            if int(typed) < len(items):\n" +
        "                chosen = sel = int(typed)\n" +
        "            typed = \"\"\n" +
        "        elif key == curses.KEY_UP:\n" +
        "            sel = max(0, sel - 1)\n" +
        "        elif key == curses.KEY_DOWN:\n" +
        "            sel = min(len(items) - 1, sel + 1)\n" +
        "        elif key in (10, 13, curses.KEY_ENTER):\n" +
        "            chosen = sel\n" +
        "        elif key == curses.KEY_MOUSE:\n" +
        "            try:\n" +
        "                _, _, y, _, button = curses.getmouse()\n" +
        "            except curses.error:\n" +
        "                continue\n" +
        "            if button & curses.BUTTON4_PRESSED:\n" +
        "                sel = max(0, sel - 3)\n" +
        "            elif button & wheel_down:\n" +
        "                sel = min(len(items) - 1, sel + 3)\n" +
        "            elif button & (curses.BUTTON1_RELEASED | curses.BUTTON1_CLICKED):\n" +
        "                if y == 0:\n" +
        "                    return None\n" +
        "                if 1 <= y <= rows and top + y - 1 < len(items):\n" +
        "                    chosen = top + y - 1\n" +
        "\n" +
        "        if chosen is not None:\n" +
        "            typed = \"\"\n" +
        "            path = os.path.join(folder, items[chosen])\n" +
        "            if items[chosen] == \"..\":\n" +
        "                if folder != ROOT:\n" +
        "                    folder = os.path.dirname(folder)\n" +
        "                    items, top, sel = listing(folder), 0, 0\n" +
        "                continue\n" +
        "            if os.path.isdir(path):\n" +
        "                folder, items, top, sel = path, listing(path), 0, 0\n" +
        "                continue\n" +
        "            return path\n" +
        "\n" +
        "        top = min(top, sel)\n" +
        "        if sel >= top + rows:\n" +
        "            top = sel - rows + 1\n" +
        "\n" +
        "\n" +
        "def main():\n" +
        "    if not os.path.isdir(ROOT):\n" +
        "        print(\"First run: termux-setup-storage\")\n" +
        "        return\n" +
        "    locale.setlocale(locale.LC_ALL, \"\")\n" +
        "    try:\n" +
        "        source = curses.wrapper(browse)\n" +
        "    except KeyboardInterrupt:\n" +
        "        return\n" +
        "    if source is None:\n" +
        "        return\n" +
        "    try:\n" +
        "        target = os.path.join(os.getcwd(), os.path.basename(source))\n" +
        "        # হুবহু একই ফাইল আগে থেকে থাকলে নতুন কপি বানানোর দরকার নেই\n" +
        "        if not (os.path.isfile(target) and filecmp.cmp(source, target, shallow=False)):\n" +
        "            target = free_name(os.getcwd(), os.path.basename(source))\n" +
        "            shutil.copyfile(source, target)\n" +
        "        print(\"Copied:\", os.path.basename(target))\n" +
        "    except OSError as error:\n" +
        "        print(\"Failed:\", error)\n" +
        "        return\n" +
        "    run(target)\n" +
        "\n" +
        "\n" +
        "if __name__ == \"__main__\":\n" +
        "    main()\n";

    private static final String SHELL_STYLE =
        "# 10X HASAN style. The app creates this file again after \"clear data\".\n" +
        "[ -n \"$BASH_VERSION\" ] || return 0\n" +
        "case $- in *i*) ;; *) return 0 ;; esac\n" +
        "\n" +
        "__hasan_n=$((RANDOM % 6))\n" +
        "\n" +
        "__hasan_prompt() {\n" +
        "    command_not_found_handle() { __hasan_missing \"$@\"; }\n" +
        "    __hasan_n=$(( (__hasan_n + 1) % 6 ))\n" +
        "    local a=$((91 + __hasan_n))\n" +
        "    local b=$((91 + (__hasan_n + 2) % 6))\n" +
        "    local t=$((91 + (__hasan_n + 4) % 6))\n" +
        "    PS1=\"\\[\\e[1;${a}m\\]╭─[\\[\\e[1;${b}m\\]10X-HASAN\\[\\e[1;${a}m\\]]─[\\[\\e[1;93m\\]\\w\\[\\e[1;${a}m\\]]\\n╰─➤ \\[\\e[1;${t}m\\]\"\n" +
        "}\n" +
        "PROMPT_COMMAND=__hasan_prompt\n" +
        "PS0='\\e[0m'\n" +
        "\n" +
    "clear\n" +
        "printf '\\e[1;%sm╭──────────────────────────────────────╮\\e[0m\\n' $((91 + __hasan_n))\n" +
        "printf '  \\e[1;91m★ \\e[1;93mWELCOME \\e[1;92mTO \\e[1;96m10X \\e[1;94mHASAN \\e[1;95mOFFICIAL \\e[1;91m★\\e[0m\\n'\n" +
        "printf '\\e[1;%sm╰──────────────────────────────────────╯\\e[0m\\n' $((91 + __hasan_n))\n" +
        "printf '  \\e[1;96mBased on 10X HASAN OFFICIAL | (HASAN.DEV)\\e[0m\\n'\n" +
        "\n" +
        "# cd with no name opens the file picker\n" +
        "cd() {\n" +
        "    if [ $# -ne 0 ]; then builtin cd \"$@\"; return; fi\n" +
        "    if ! command -v python >/dev/null 2>&1; then\n" +
        "        echo \"Installing python (first time only, internet needed)...\"\n" +
        "        pkg install -y python || return 1\n" +
        "    fi\n" +
        "    if [ ! -d \"$HOME/storage/shared\" ]; then\n" +
        "        termux-setup-storage\n" +
        "        echo \"Tap Allow, then type cd again.\"\n" +
        "        return\n" +
        "    fi\n" +
        "    python \"$PREFIX/share/hasan/pick.py\"\n" +
        "}\n" +
        "\n" +
        "# python file.py also installs missing modules\n" +
        "python() {\n" +
        "    if [[ $# -ge 1 && $1 == *.py && -f $1 ]]; then\n" +
        "        command python \"$PREFIX/share/hasan/autorun.py\" \"$@\"\n" +
        "    else\n" +
        "        command python \"$@\"\n" +
        "    fi\n" +
        "}\n" +
        "\n" +
        "# A well known command is missing: install it, then run it again\n" +
        "__hasan_missing() {\n" +
        "    local package=\"\"\n" +
        "    case $1 in\n" +
        "        git|nano|wget|curl|php|ruby|ffmpeg|zip|unzip|jq|figlet|toilet|vim|tree|clang|make|python) package=$1 ;;\n" +
        "        node|npm) package=nodejs ;;\n" +
        "        gcc) package=clang ;;\n" +
        "        pip) package=python-pip ;;\n" +
        "    esac\n" +
        "    if [ -z \"$package\" ] || [ -n \"$__hasan_installing\" ]; then\n" +
        "        echo \"$1: command not found\" >&2\n" +
        "        return 127\n" +
        "    fi\n" +
        "    echo \">>> Installing: $package\"\n" +
                "    __hasan_installing=1\n" +
        "    if ! pkg install -y \"$package\"; then\n" +
        "        unset __hasan_installing\n" +
        "        return 127\n" +
        "    fi\n" +
        "    clear\n" +
        "    hash -r\n" +
        "    \"$@\"\n" +
        "    local rc=$?\n" +
        "    unset __hasan_installing\n" +
        "    return $rc\n" +
        "}\n";

    /** Writes the colour prompt and welcome text. Call only after the bootstrap is installed. */
    public static void installStyle() {
        File prefix = new File(TermuxConstants.TERMUX_PREFIX_DIR_PATH);
        // Never create the prefix ourselves, or the bootstrap install would be skipped.
        if (!new File(prefix, "bin/bash").exists()) return;
        try {
            File folder = new File(prefix, "etc/profile.d");
            folder.mkdirs();
            try (OutputStream out = new FileOutputStream(new File(folder, "zz-hasan.sh"))) {
                out.write(SHELL_STYLE.getBytes(StandardCharsets.UTF_8));
            }
            File share = new File(prefix, "share/hasan");
            share.mkdirs();
            try (OutputStream out = new FileOutputStream(new File(share, "pick.py"))) {
                out.write(PICKER.getBytes(StandardCharsets.UTF_8));
            }
            try (OutputStream out = new FileOutputStream(new File(share, "autorun.py"))) {
                out.write(AUTORUN.getBytes(StandardCharsets.UTF_8));
            }
            // Hide the default "Welcome to Termux" text.
            File home = new File(TermuxConstants.TERMUX_HOME_DIR_PATH);
            home.mkdirs();
            new File(home, ".hushlogin").createNewFile();
        } catch (IOException e) {
            Log.w("BannerView", "Could not install shell style", e);
        }
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BannerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // In landscape, do not let the banner take over the screen.
        float limit = getResources().getDisplayMetrics().heightPixels * 0.35f;
        setMeasuredDimension(width, (int) Math.min(width * 0.42f, limit));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        paint.setShader(new LinearGradient(0, 0, w, 0, RAINBOW, null, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float stroke = Math.max(2f, h * 0.012f);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        canvas.drawRect(stroke, stroke, w - stroke, h - stroke, paint);
        canvas.drawLine(stroke, h * 0.74f, w - stroke, h * 0.74f, paint);

        paint.setStyle(Paint.Style.FILL);
        float unit = Math.min(w * 0.90f / columns(LINE_ONE), h * 0.27f / 7);
        float first = columns(LINE_ONE) * unit;
        float left = (w - first) / 2;
        drawWord(canvas, LINE_ONE, left, h * 0.07f, unit);
        // Second line is aligned to the right edge of the first line.
        drawWord(canvas, LINE_TWO, left + first - columns(LINE_TWO) * unit, h * 0.40f, unit);

        paint.setTextSize(h * 0.11f);
        float textWidth = paint.measureText(SUBTITLE);
        if (textWidth > w * 0.92f) paint.setTextSize(h * 0.11f * w * 0.92f / textWidth);
        canvas.drawText(SUBTITLE, w / 2, h * 0.87f - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private static int columns(String word) {
        int total = -1;
        for (int i = 0; i < word.length(); i++) total += word.charAt(i) == ' ' ? 3 : 6;
        return total;
    }

    private void drawWord(Canvas canvas, String word, float x, float y, float unit) {
        for (int i = 0; i < word.length(); i++) {
            int index = LETTERS.indexOf(word.charAt(i));
            if (index < 0) {
                x += 3 * unit;
                continue;
            }
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < 5; col++) {
                    if (GLYPHS[index][row].charAt(col) == '#') {
                        canvas.drawRect(x + col * unit, y + row * unit,
                            x + (col + 1) * unit + 0.5f, y + (row + 1) * unit + 0.5f, paint);
                    }
                }
            }
            x += 6 * unit;
        }
    }
}
