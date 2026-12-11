# دليل بناء ملف JAR واختبار التشغيل — Royal Empire RONAN v18.0

## 1) ملاحظة شفافة حول بيئة التجميع
تم التحقق من بيئة الحاوية الحالية ولم تتوفر فيها أدوات `JDK 25` أو `Maven` لتوليد ملف `.jar` محلياً، لذا تم توفير كامل الكود المصدري النظيف وملفات Maven وGitHub Actions الجاهزة للبناء الفوري عبر الخادم أو GitHub.

## 2) التجميع المحلي عبر Maven (ينتج ملف JAR مظلل جاهز)
تأكد من تثبيت **JDK 25** (مثل Eclipse Temurin 25) و**Apache Maven 3.9+**، ثم نفّذ داخل مجلد `plugin-source`:
```bash
mvn -B clean package
```
سيظهر الملف النهائي في:
```text
target/RoyalEmpireRONAN-18.0-Paper26.3-AIArchitect.jar
```
(تم ضبط `maven-shade-plugin` لترحيل `com.google.gson` إلى `com.royalempire.ronan.libs.gson` ومنع أي تعارض مع مكتبات السيرفر).

## 3) التجميع التلقائي عبر GitHub Actions (ملف JAR واحد)
- عند رفع المشروع كاملاً إلى GitHub، يعمل ملف `.github/workflows/build.yml` الموجود في جذر المستودع تلقائياً على `Temurin JDK 25` ويدخل إلى `plugin-source/` ثم ينفّذ `mvn -B -ntp clean package` ويزيل `original-*.jar` ويتحقق من محتوى الـ JAR ويرفع ملفاً واحداً فقط (`RoyalEmpireRONAN-18.0-Paper26.3-AIArchitect.jar`) في قسم Artifacts.
- وإذا رفعت مجلد `plugin-source` وحده كمستودع مستقل، فسيعمل ملف `plugin-source/.github/workflows/build.yml` تلقائياً بالخطوات نفسها.

## 4) متغيرات البيئة لمفاتيح OpenAI (لا تُكتب في config.yml)
قبل تشغيل Paper، اضبط المفتاحين في نظام التشغيل أو سكربت التشغيل (`start.sh` أو `systemd`):
```bash
export RONAN_OPENAI_PRIMARY_KEY="sk-..."
export RONAN_OPENAI_SECONDARY_KEY="sk-..."
```

## 5) اختبارات التحقق الموصى بها على سيرفر تجريبي (Paper 26.3)
1. ضع الـ JAR في `plugins/` وشغّل السيرفر وتأكد من رسالة: `Royal Empire RONAN v18.0 ... enabled!` دون أخطاء.
2. نفّذ `/ronan ai قصر ملكي رخام 25` وتأكد من ظهور المعاينة ثلاثية الأبعاد بالجسيمات على التضاريس، ثم نفّذ `/ronan confirm` وراقب المراحل الأربع على BossBar، ثم اختبر `/ronan undo`.
3. اختبر `/ronan autobuild castle` للتأكد من تنزيل `.schem` أو `.litematic`، وتجربة `/ronan buildfile <name> --rotate 90 --mirror`.
4. اختبر عدم قدرة لاعب عادي على تنفيذ أوامر الإدارة أو فتح/تزوير قوائم `RonanMenuHolder`.
