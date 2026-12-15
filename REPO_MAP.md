# Peta repo (otomatis, jangan diedit)
Format: L<baris> deklarasi.

## app/src/main/java/com/emrobinso/colokpas/AdminReceiver.kt (6 baris)
- L6 class AdminReceiver : DeviceAdminReceiver()

## app/src/main/java/com/emrobinso/colokpas/BootReceiver.kt (17 baris)
- L9 class BootReceiver : BroadcastReceiver()
  - L10 override fun onReceive(context: Context, intent: Intent)

## app/src/main/java/com/emrobinso/colokpas/ChargeLogic.kt (312 baris)
- L12 class LogicConfig
- L24 class Attempt(val n: Int, val startT: Long)
- L39 class Session(val startT: Long)
- L46 class AttemptSummary( val n: Int, val avg: Int, val max: Int, val grade: String?, val durMs: Long, val stable: Boolean )
- L55 class SessionSummary( val startT: Long, val endT: Long, val durMs: Long, val flaps: Int, val reason: String, val avgMa: Double, val maxMa: Int, val at…
- L66 class SampleOut
- L74 interface TrackerHooks
  - L75 fun attemptStart(a: Attempt, newSession: Boolean)
  - L76 fun attemptEnd(a: Attempt)
  - L77 fun sessionEnd(s: SessionSummary)
  - L78 fun unplugCommitted(t: Long)
- L83 fun toMilliamp(raw: Long): Int
- L89 fun pickInvert(mode: String, recent: List<Int>): Boolean
- L97 fun gradeOf(avg: Double, thr: Int): String
- L101 fun etaMinutes(pct: Float, capMah: Int, avgMa: Double): Int?
- L106 class Tracker(val cfg: LogicConfig, var hooks: TrackerHooks? = null)
  - L114 fun plug(t: Long): String
  - L146 fun unplug(t: Long): String
  - L152 private fun finalizeAttempt(a: Attempt, t: Long)
  - L163 private fun commitUnplug()
  - L178 fun tick(t: Long)
  - L187 fun endSession(reason: String, t: Long): SessionSummary?
  - L223 fun sample(t: Long, mA: Int): SampleOut?
  - L261 fun statusOf(mA: Int, t: Long): String
  - L276 fun screenOffDue(t: Long): Boolean
  - L283 fun markScreenOff()
  - L289 fun overlayVisible(t: Long): Boolean
- L299 class StatusMeta(val label: String, val cls: String)
- L301 fun statusMeta(key: String): StatusMeta

## app/src/main/java/com/emrobinso/colokpas/ChargeService.kt (435 baris)
- L36 class ChargeService : Service()
  - L38 companion object
  - L74 private fun now(): Long
  - L146 override fun onBind(intent: Intent?): IBinder?
  - L148 override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
  - L150 override fun onCreate()
  - L185 override fun onDestroy()
  - L200 private fun isActive(): Boolean
  - L203 private fun ensureLoop()
  - L211 private fun acquireWl()
  - L219 private fun releaseWl()
  - L225 private fun readBattery(i: Intent)
  - L242 private fun doSample(t: Long)
  - L274 private fun checkScreen(t: Long)
  - L290 private fun alertWake(why: String)
  - L304 private fun tone(kind: Int)
  - L321 private fun publish(t: Long)
  - L375 private fun updateOverlay(t: Long, key: String)
  - L401 private fun updateNotification(t: Long, key: String, best: Double?)
  - L418 private fun buildNotification(title: String, text: String): Notification

## app/src/main/java/com/emrobinso/colokpas/HistoryStore.kt (109 baris)
- L8 class HistoryItem( val startedAt: Long, val durMs: Long, val avg: Int, val max: Int, val flaps: Int, val tmax: Float, val reason: String, val attempts…
- L20 object HistoryStore
  - L23 fun init(ctx: Context)
  - L29 fun add(item: HistoryItem)
  - L34 fun replaceAll(list: List<HistoryItem>)
  - L40 private fun load(): List<HistoryItem>
  - L82 private fun toJson(list: List<HistoryItem>): JSONArray

## app/src/main/java/com/emrobinso/colokpas/MainActivity.kt (159 baris)
- L38 class MainActivity : ComponentActivity()
  - L41 override fun onCreate(savedInstanceState: Bundle?)
  - L54 override fun onResume()
- L62 @Composable fun ColokPasApp(resumeTick: Int)
- L86 @Composable private fun AppBody(resumeTick: Int)

## app/src/main/java/com/emrobinso/colokpas/Monitor.kt (39 baris)
- L9 class Pt(val t: Long, val v: Int?)
- L11 class AttemptView( val n: Int, val avg: Double?, val grade: String?, val isNow: Boolean, val best: Boolean )
- L20 object Monitor

## app/src/main/java/com/emrobinso/colokpas/Onboarding.kt (189 baris)
- L39 class SnackState
  - L45 fun show(m: String, a: String? = null, f: (() -> Unit)? = null)
- L54 @Composable fun SnackHost(s: SnackState, modifier: Modifier = Modifier)
- L90 @Composable fun WizardScreen(resumeTick: Int, onDone: () -> Unit)
- L136 @Composable private fun PermItem(title: String, desc: String, granted: Boolean, onAllow: () -> Unit)
- L155 @Composable fun FullScreenMode(onClose: () -> Unit)

## app/src/main/java/com/emrobinso/colokpas/Overlay.kt (233 baris)
- L18 class OverlayModel( val num: String, val sub: String, val temp: String, val label: String, val cls: String )
- L30 class Overlay(private val ctx: Context)
  - L73 private fun dp(v: Int): Int
  - L75 private fun colorFor(cls: String): Int
  - L83 private fun flags(through: Boolean): Int
  - L91 fun update(show: Boolean, m: OverlayModel)
  - L159 private fun place(p: WindowManager.LayoutParams)
  - L179 private fun handleTouch(e: MotionEvent): Boolean
  - L222 fun detach()

## app/src/main/java/com/emrobinso/colokpas/PantauScreen.kt (345 baris)
- L50 @Composable fun PantauScreen(onFull: () -> Unit)
- L66 @Composable private fun HeroCard(onFull: () -> Unit)
- L109 @Composable private fun StatBox(value: String, label: String, modifier: Modifier)
- L124 @Composable private fun ChartCard(rev: Int)
- L226 @Composable private fun SessionCard()
- L272 @Composable fun AttemptRow(a: AttemptView)
- L322 @Composable private fun ServiceCard()
- L345 fun bigColor(cls: String, p: Pal): Color

## app/src/main/java/com/emrobinso/colokpas/Perms.kt (58 baris)
- L12 object Perms
  - L13 fun overlay(ctx: Context): Boolean
  - L15 fun admin(ctx: Context): Boolean
  - L20 fun battery(ctx: Context): Boolean
  - L25 fun requestOverlay(ctx: Context)
  - L35 fun requestAdmin(ctx: Context)
  - L49 fun requestBattery(ctx: Context)

## app/src/main/java/com/emrobinso/colokpas/Prefs.kt (98 baris)
- L10 object Prefs
  - L32 fun init(ctx: Context)
  - L38 private fun load()
  - L64 private fun save()
  - L93 fun update(block: Prefs.() -> Unit)

## app/src/main/java/com/emrobinso/colokpas/RiwayatScreen.kt (174 baris)
- L34 private fun histGrade(h: HistoryItem): String
- L40 @Composable fun RiwayatScreen(snack: SnackState)
- L102 @Composable private fun HistRow(h: HistoryItem, onClick: () -> Unit)
- L145 @Composable private fun DetailBody(h: HistoryItem)

## app/src/main/java/com/emrobinso/colokpas/SetelanScreen.kt (329 baris)
- L41 @Composable fun SetelanScreen(resumeTick: Int, onOpenWizard: () -> Unit)
- L221 fun startMonitor(ctx: Context)
- L226 @Composable private fun PermLine(label: String, ok: Boolean)
- L241 @Composable private fun SetSlider( label: String, help: String, value: Float, vmin: Float, vmax: Float, step: Float, shown: String, onChange: (Float) …
- L278 @Composable private fun SwitchRow(title: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit)
- L304 @Composable private fun ChipRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit)

## app/src/main/java/com/emrobinso/colokpas/Theme.kt (156 baris)
- L29 class Pal( val bg: Color, val surface: Color, val surface2: Color, val on: Color, val muted: Color, val primary: Color, val onPrimary: Color, val line…
- L57 fun clsBg(cls: String, p: Pal): Color
- L65 fun clsFg(cls: String, p: Pal): Color
- L73 fun gradeCls(grade: String?): String
- L80 fun fmtDur(ms: Long): String
- L88 fun fmtWhen(epoch: Long): String
- L93 @Composable fun T( text: String, size: Int = 15, bold: Boolean = false, color: Color = Color.Unspecified, modifier: Modifier = Modifier, align: TextAl…
- L113 @Composable fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
- L129 @Composable fun PButton( text: String, modifier: Modifier = Modifier, filled: Boolean = true, danger: Boolean = false, onClick: () -> Unit )
- L153 @Composable fun Divider1()

## Konfigurasi
- app/build.gradle.kts
- app/src/main/AndroidManifest.xml
- build.gradle.kts
- settings.gradle.kts
