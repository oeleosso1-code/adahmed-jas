# Royal Empire RONAN v18.0 — Java 25 / PaperMC 26.3 Master Architect & Justice Edition

نسخة هندسية متكاملة ومُعاد هيكلتها إلى **7 حزم نظيفة** داخل `com.royalempire.ronan`، ومصممة خصيصاً لـ **Java 25** و**Paper 26.3** (مع دعم اختياري لـ **Geyser/Floodgate** و**Citizens**).

## البنية المعمارية (7 حزم مستقلة)
- `core`: نقطة التشغيل `RoyalEmpirePlugin`، محرك الإعدادات `RonanConfig`، موجه الأوامر والـ TabCompleter `CommandRouter`، واستخدام **Java 25 Virtual Threads**.
- `security`: الحارس `SecurityGuard` (تحقق UUID فقط للإمبراطور، حظر SSRF عبر فحص DNS `InetAddress`، منع Zip-Slip، وحظر البلوكات الخطرة) ورادار الأحداث `SecurityMonitor`.
- `justice`: `RankManager` (20 رتبة بألوان Hex فريدة ووسم `[JE]/[BE]`) و`JusticeManager` (الانضباط التدريجي، العهدة الكاملة `ItemStack`، قائمة المطلوبين والصيادين، السجن والنفي، التحقيق الجنائي، وGuarded Rollback).
- `architect`:
  - `SemanticPromptParser`: محلل ثنائي اللغة (عربي/إنجليزي) لاستخراج النوع والطراز والخامات والأبعاد والطوابق.
  - `OpenAiDirector`: اتصال Virtual Threads مزدوج المفاتيح (`RONAN_OPENAI_PRIMARY_KEY` / `RONAN_OPENAI_SECONDARY_KEY`) مع التبديل التلقائي عند الفشل.
  - `ArchitecturalComposer`: توليد معماري متعدد الطبقات (قواعد متدرجة، أعمدة، أقواس، نوافذ مؤطّرة بزجاج ملون، شرفات، قباب وأسقف مائلة، مآذن، إضاءة معلّقة).
  - `SchematicCodec` & `LitematicParser`: فك مخططات `.schem` (Sponge v2/v3) و`.litematic` خارج الخيط الرئيسي بميزانية ذاكرة محمية.
  - `SpatialTransform`: تدوير وانعكاس متوافق مع `BlockData` واتجاه نظر اللاعب، محاذاة التضاريس، وأعمدة التثبيت السفلية لمنع طفو المباني.
  - `PreviewSession`: معاينة حدود 3D بالجسيمات مع تأكيد `/ronan confirm` أو تجاوز فوري `--now`.
  - `ArchitectEngine`: تنفيذ في **4 مراحل مرتبة حسب الـ Chunk** مع التحميل المسبق غير المتزامن (`getChunkAtAsync`)، ومراقبة TPS/MSPT لحظياً، وBossBar حي، وتراجع مضغوط `.rundo`.
- `npc`: إدارة شخصية `RONAN Player-NPC` عبر Citizens للمطاردة والحماية والدورية.
- `gui`: واجهة البوصلة الموحدة المحمية برمز `RonanMenuHolder` (`InventoryHolder`) لمنع التزوير كلياً.
- `storage`: حفظ غير متزامن وذري (`Temporary + Atomic Move`) لملف `ronan-data.yml`.

## أهم الأوامر
```text
/ronan open | rank | ranks | wanted | capture <Player>
/ronan ai <وصف المبنى> [--now] [--rotate <0|90|180|270|auto>] [--mirror]
/ronan build <وصف سريع بدون OpenAI> [--now] [--rotate auto] [--mirror]
/ronan autobuild <بحث وتحميل مخطط جاهز من الإنترنت> [--now]
/ronan search <query> | fetch <ModrinthID> | import <HTTPS_URL> | schematics
/ronan buildfile <filename> [--rotate 90] [--mirror] [--now] [--replace CONFIRM]
/ronan confirm | cancelpreview | preview | buildstatus | pausebuild | resumebuild | turbo | undo
/ronan brain | keys | switchkey | investigate <Player> | rollback <Player> [minutes]
```
