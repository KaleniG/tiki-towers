/* The window, keys and gamepad for Tiki Towers, a game for mobile phones from 2008.
 *
 *   java -Dfile.encoding=ISO_8859_1 -cp FREEJ2ME:. TikiTowers GAME.jar full|WIDTHxHEIGHT
 *
 * The phone itself comes from FreeJ2ME-Plus, which is used as a library here. Its own window
 * has a menu bar, white borders and keys that suit any game; this one suits this game.
 * Progress is kept in the folder this is started in.
 */
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.recompile.mobile.*;

public class TikiTowers extends JPanel {
  static final int W = 240, H = 320; // the phone's screen
  static final int LEFT_SOFT = 0, RIGHT_SOFT = 1, UP = 2, LEFT = 3, FIRE = 4, RIGHT = 5, DOWN = 6;
  static final int KEYS = 7;
  static final Color BACK = Color.BLACK;

  final Dimension small;
  JFrame frame;
  boolean full;
  /* Who holds which of the phone's keys: the keyboard, the mouse and each gamepad */
  final Map<Object, Set<Integer>> holding = new HashMap<>();
  final long[] repeat = new long[KEYS];
  final BufferedImage picture = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
  BufferedImage large;
  long mouseMoved;

  TikiTowers(boolean full, Dimension small) {
    this.full = full;
    this.small = small;
    setBackground(BACK);
    setPreferredSize(small);
    setFocusable(true);
    setFocusTraversalKeysEnabled(false);
    addKeyListener(new KeyAdapter() {
      public void keyPressed(KeyEvent e) { key(e, true); }
      public void keyReleased(KeyEvent e) { key(e, false); }
    });
    addMouseListener(new MouseAdapter() {
      public void mousePressed(MouseEvent e) {
        int k = e.getButton() == MouseEvent.BUTTON1 ? label(e.getX(), e.getY()) : -1;
        if (k >= 0) hold("mouse", k, true);
      }
      public void mouseReleased(MouseEvent e) { letGo("mouse"); }
    });
    addMouseMotionListener(new MouseMotionAdapter() {
      public void mouseMoved(MouseEvent e) {
        mouseMoved = System.currentTimeMillis();
        setCursor(label(e.getX(), e.getY()) >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : null);
      }
    });
    addFocusListener(new FocusAdapter() {
      public void focusLost(FocusEvent e) { letGo("keyboard"); }
    });
  }

  // ── keys ──────────────────────────────────────────────────────────────────
  static int phoneKey(int code) {
    switch (code) {
      case KeyEvent.VK_UP: case KeyEvent.VK_KP_UP: case KeyEvent.VK_W: case KeyEvent.VK_NUMPAD8: return UP;
      case KeyEvent.VK_DOWN: case KeyEvent.VK_KP_DOWN: case KeyEvent.VK_S: case KeyEvent.VK_NUMPAD2: return DOWN;
      case KeyEvent.VK_LEFT: case KeyEvent.VK_KP_LEFT: case KeyEvent.VK_A: case KeyEvent.VK_NUMPAD4: return LEFT;
      case KeyEvent.VK_RIGHT: case KeyEvent.VK_KP_RIGHT: case KeyEvent.VK_D: case KeyEvent.VK_NUMPAD6: return RIGHT;
      case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: case KeyEvent.VK_5: case KeyEvent.VK_NUMPAD5: return FIRE;
      case KeyEvent.VK_TAB: case KeyEvent.VK_CONTROL: case KeyEvent.VK_Q: return LEFT_SOFT;
      case KeyEvent.VK_ESCAPE: case KeyEvent.VK_BACK_SPACE: return RIGHT_SOFT;
      default: return -1;
    }
  }

  void key(KeyEvent e, boolean down) {
    int code = e.getKeyCode();
    if (down && code == KeyEvent.VK_Q && e.isControlDown()) System.exit(0);
    if (code == KeyEvent.VK_F11 || (code == KeyEvent.VK_ENTER && e.isAltDown())) {
      if (down) { letGo("keyboard"); open(!full); }
      return;
    }
    int k = phoneKey(code);
    if (k >= 0) hold("keyboard", k, down);
  }

  boolean held(int k) {
    for (Set<Integer> s : holding.values()) if (s.contains(k)) return true;
    return false;
  }

  synchronized void hold(Object who, int k, boolean down) {
    boolean before = held(k);
    Set<Integer> mine = holding.computeIfAbsent(who, x -> new HashSet<>());
    if (down) mine.add(k); else mine.remove(k);
    if (held(k) == before) return;
    int phone = Mobile.getMobileKey(Mobile.convertAWTKeycode(k));
    MobilePlatform.pressedKeys[Mobile.convertAWTKeycode(k)] = down;
    if (down) MobilePlatform.keyPressed(phone); else MobilePlatform.keyReleased(phone);
    repeat[k] = System.currentTimeMillis() + 400;
  }

  synchronized void letGo(Object who) {
    for (int k : new ArrayList<>(holding.getOrDefault(who, Collections.emptySet()))) hold(who, k, false);
  }

  synchronized void repeatKeys() {
    long now = System.currentTimeMillis();
    for (int k = 0; k < KEYS; k++) if (held(k) && now >= repeat[k]) {
      MobilePlatform.keyRepeated(Mobile.getMobileKey(Mobile.convertAWTKeycode(k)));
      repeat[k] = now + 50;
    }
  }

  // ── gamepads, on Linux ────────────────────────────────────────────────────
  /* The kernel's old interface for joysticks: messages of 8 bytes, with a value, a type and
     a number. A, B, X and Y are 0 to 3 on nearly all of them. */
  void gamepad(File device) {
    try (InputStream in = new FileInputStream(device)) {
      byte[] m = new byte[8];
      int[] axis = new int[256];
      int trigger = 0; // axes that rest at one end
      while (in.readNBytes(m, 0, 8) == 8) {
        int value = (short) ((m[4] & 0xff) | m[5] << 8), type = m[6], number = m[7] & 0xff;
        if ((type & 1) != 0) {
          int k = number == 0 ? FIRE : number == 1 || number == 7 || number == 9 ? RIGHT_SOFT
            : number == 2 || number == 3 ? LEFT_SOFT : -1;
          if (k >= 0) hold(device, k, value != 0);
        } else if ((type & 2) != 0 && (number < 2 || number == 6 || number == 7)) {
          axis[number] = value;
          int x = far(axis[0]) != 0 ? far(axis[0]) : far(axis[6]);
          int y = far(axis[1]) != 0 ? far(axis[1]) : far(axis[7]);
          /* The game has no diagonals; the stick goes where it is pushed further. */
          if (x != 0 && y != 0) { if (Math.abs(axis[0]) > Math.abs(axis[1])) y = 0; else x = 0; }
          hold(device, LEFT, x < 0); hold(device, RIGHT, x > 0);
          hold(device, UP, y < 0); hold(device, DOWN, y > 0);
        }
      }
    } catch (IOException e) { /* unplugged */ }
    letGo(device);
  }

  static int far(int value) { return value < -16000 ? -1 : value > 16000 ? 1 : 0; }

  /* Tablets, and the mouse of a virtual machine, show up there too; they have none of the
     buttons 0x120 to 0x13f. Linux writes the list as hexadecimal words of 64 bits. */
  static boolean isGamepad(int number) {
    File list = new File("/sys/class/input/js" + number + "/device/capabilities/key");
    try (BufferedReader in = new BufferedReader(new FileReader(list))) {
      String[] words = in.readLine().trim().split(" +");
      return words.length > 4 && Long.parseUnsignedLong(words[words.length - 5], 16) >>> 32 != 0;
    } catch (IOException | RuntimeException e) { return false; }
  }

  void lookForGamepads() {
    Set<File> open = Collections.synchronizedSet(new HashSet<>());
    while (true) {
      for (int i = 0; i < 8; i++) {
        File device = new File("/dev/input/js" + i);
        if (!device.canRead() || !isGamepad(i) || !open.add(device)) continue;
        thread("gamepad", () -> { gamepad(device); open.remove(device); });
      }
      sleep(1000);
    }
  }

  // ── the picture ───────────────────────────────────────────────────────────
  Rectangle place() {
    int w = getWidth(), h = getHeight();
    if (w * H > h * W) w = h * W / H; else h = w * H / W;
    return new Rectangle((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
  }

  /* The words in the lower corners belong to the two keys below a phone's screen */
  int label(int x, int y) {
    Rectangle r = place();
    if (!r.contains(x, y) || (y - r.y) * H / r.height < H - 45) return -1;
    int at = (x - r.x) * W / r.width;
    return at < 80 ? LEFT_SOFT : at > W - 80 ? RIGHT_SOFT : -1;
  }

  void newPicture() {
    PlatformImage screen = Mobile.getPlatform().getLcdFrontbuffer();
    synchronized (picture) {
      Graphics g = picture.getGraphics();
      g.drawImage(screen.getCanvas(), 0, 0, null);
      g.dispose();
    }
    repaint();
  }

  /* Sharp pixels at any size: first enlarged by a whole number, then made to fit. */
  public void paintComponent(Graphics graphics) {
    super.paintComponent(graphics);
    Rectangle r = place();
    if (r.width < 1 || r.height < 1) return;
    int times = Math.max(1, (r.width + W - 1) / W);
    if (large == null || large.getWidth() != W * times)
      large = new BufferedImage(W * times, H * times, BufferedImage.TYPE_INT_RGB);
    Graphics g = large.getGraphics();
    synchronized (picture) { g.drawImage(picture, 0, 0, W * times, H * times, null); }
    g.dispose();
    ((Graphics2D) graphics).setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    graphics.drawImage(large, r.x, r.y, r.width, r.height, null);
    Toolkit.getDefaultToolkit().sync();
  }

  void open(boolean full) {
    this.full = full;
    JFrame old = frame;
    frame = new JFrame("Tiki Towers");
    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frame.getContentPane().setBackground(BACK);
    frame.setBackground(BACK);
    try (InputStream icon = TikiTowers.class.getResourceAsStream("icon.png")) {
      if (icon != null) frame.setIconImage(ImageIO.read(icon));
    } catch (IOException e) { /* then without */ }
    if (old != null) old.remove(this);
    frame.add(this);
    if (full) {
      GraphicsDevice screen = (old != null ? old : frame).getGraphicsConfiguration().getDevice();
      frame.setUndecorated(true);
      frame.setBounds(screen.getDefaultConfiguration().getBounds());
      frame.setVisible(true);
      screen.setFullScreenWindow(frame);
    } else {
      frame.setMinimumSize(new Dimension(W, H));
      frame.pack();
      frame.setLocationRelativeTo(null);
      frame.setVisible(true);
    }
    if (old != null) old.dispose();
    requestFocusInWindow();
  }

  // ── start ─────────────────────────────────────────────────────────────────
  static void sleep(int ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { /* go on */ } }

  static void thread(String name, Runnable what) {
    Thread t = new Thread(what, name);
    t.setDaemon(true);
    t.start();
  }

  static void settings() {
    Map<String, String> phone = Mobile.config.settings, all = Mobile.config.sysSettings;
    phone.put("scrwidth", "" + W);
    phone.put("scrheight", "" + H);
    /* A better set of instruments for the music, if the start script put one there */
    String[] fonts = new File("freej2me_system/customMIDI").list((d, n) -> n.toLowerCase().endsWith(".sf2"));
    all.put("soundfont", fonts != null && fonts.length > 0 ? "Custom" : "Default");
    Mobile.updateSettings();
  }

  public static void main(String[] args) throws Exception {
    if (args.length != 2) {
      System.err.println("Usage: TikiTowers GAME.jar full|WIDTHxHEIGHT");
      System.exit(2);
    }
    boolean full = args[1].equals("full");
    String[] size = (full ? "480x640" : args[1]).split("x");
    TikiTowers game = new TikiTowers(full, new Dimension(Integer.parseInt(size[0]), Integer.parseInt(size[1])));

    Mobile.setPlatform(new MobilePlatform(W, H), TikiTowers::settings);
    SwingUtilities.invokeAndWait(() -> game.open(full));
    Mobile.getPlatform().setPainter(() -> {
      if (MobilePlatform.appTerminated) System.exit(0); // Exit in the game's menu
      game.newPicture();
    });
    if (!Mobile.getPlatform().load(new File(args[0]).toURI().toString())) {
      System.err.println("This is not a game for phones: " + args[0]);
      System.exit(1);
    }
    settings();
    Mobile.getPlatform().runJar();

    thread("gamepads", game::lookForGamepads);
    Cursor none = Toolkit.getDefaultToolkit().createCustomCursor(
      new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), new Point(0, 0), "none");
    while (true) {
      game.repeatKeys();
      if (System.currentTimeMillis() - game.mouseMoved > 2000 && game.getCursor() != none) game.setCursor(none);
      sleep(20);
    }
  }
}
