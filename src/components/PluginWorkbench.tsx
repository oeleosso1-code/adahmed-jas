import { useMemo, useState } from 'react';
import { Check, Copy, Download, FileCode2, Terminal } from 'lucide-react';
import type { PluginConfigState } from '../plugin/ronanBundleMeta';
import { getRonanV18BundleFiles } from '../utils/pluginZipExporter';

interface PluginWorkbenchProps {
  config: PluginConfigState;
  onChangeConfig: (next: PluginConfigState) => void;
  onDownloadZip: () => void;
  isExportingZip: boolean;
}

export function PluginWorkbench({
  config,
  onChangeConfig,
  onDownloadZip,
  isExportingZip,
}: PluginWorkbenchProps) {
  const files = useMemo(() => getRonanV18BundleFiles(config), [config]);
  const [selectedPath, setSelectedPath] = useState<string>(files[0].path);
  const [copiedPath, setCopiedPath] = useState<string | null>(null);

  const activeFile = files.find((f) => f.path === selectedPath) ?? files[0];

  const handleCopy = async (text: string, id: string) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedPath(id);
      window.setTimeout(() => setCopiedPath(null), 1800);
    } catch {
      // Clipboard fallback not needed in standard browser context
    }
  };

  return (
    <div className="space-y-8">
      {/* Configuration & Environment Key Guide */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <section className="lg:col-span-7 bg-[#121A2B] border border-slate-800 rounded-xl p-6 space-y-5">
          <div className="flex items-center justify-between gap-4 border-b border-slate-800 pb-4">
            <div>
              <h2 className="text-lg font-semibold text-slate-100">إعدادات محرك البناء والسرعة (config.yml)</h2>
              <p className="text-xs text-slate-400 mt-1">
                تُحقن هذه القيم مباشرة داخل ملف الإعدادات عند تنزيل حزمة البلوقن الكاملة.
              </p>
            </div>
            <button
              type="button"
              onClick={onDownloadZip}
              disabled={isExportingZip}
              className="px-4 py-2 rounded-lg bg-amber-500 hover:bg-amber-400 disabled:opacity-60 text-slate-950 text-xs font-semibold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0"
            >
              <Download className="w-4 h-4" />
              <span>{isExportingZip ? 'جاري التجهيز...' : 'تنزيل الحزمة كاملة ZIP'}</span>
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <label className="block space-y-1.5">
              <span className="text-xs font-medium text-slate-300">سرعة البناء التيربو (بلوك / تيك)</span>
              <input
                type="number"
                min={120}
                max={2000}
                step={50}
                value={config.turboBlocksPerTick}
                onChange={(e) =>
                  onChangeConfig({ ...config, turboBlocksPerTick: Math.max(120, Math.min(2000, Number(e.target.value) || 900)) })
                }
                className="w-full bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-3 py-2 text-sm font-mono text-slate-100 outline-none"
              />
            </label>

            <label className="block space-y-1.5">
              <span className="text-xs font-medium text-slate-300">السرعة القياسية (بلوك / تيك)</span>
              <input
                type="number"
                min={40}
                max={600}
                step={20}
                value={config.normalBlocksPerTick}
                onChange={(e) =>
                  onChangeConfig({ ...config, normalBlocksPerTick: Math.max(40, Math.min(600, Number(e.target.value) || 220)) })
                }
                className="w-full bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-3 py-2 text-sm font-mono text-slate-100 outline-none"
              />
            </label>

            <label className="block space-y-1.5">
              <span className="text-xs font-medium text-slate-300">نموذج OpenAI المعماري</span>
              <select
                value={config.aiModel}
                onChange={(e) => onChangeConfig({ ...config, aiModel: e.target.value })}
                className="w-full bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-3 py-2 text-sm font-mono text-slate-100 outline-none"
              >
                <option value="gpt-5.4-mini">gpt-5.4-mini</option>
                <option value="gpt-5.4">gpt-5.4</option>
                <option value="gpt-4.1-mini">gpt-4.1-mini</option>
              </select>
            </label>

            <label className="block space-y-1.5">
              <span className="text-xs font-medium text-slate-300">المفتاح الأساسي الافتراضي</span>
              <select
                value={config.activeKeyIndex}
                onChange={(e) => onChangeConfig({ ...config, activeKeyIndex: Number(e.target.value) === 2 ? 2 : 1 })}
                className="w-full bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-3 py-2 text-sm text-slate-100 outline-none"
              >
                <option value={1}>المفتاح الأول (Primary) مع تبديل تلقائي</option>
                <option value={2}>المفتاح الثاني (Secondary) مع تبديل تلقائي</option>
              </select>
            </label>

            <label className="block space-y-1.5">
              <span className="text-xs font-medium text-slate-300">الحد الأدنى لـ TPS قبل الإيقاف الوقائي</span>
              <input
                type="number"
                min={10}
                max={19.8}
                step={0.5}
                value={config.pauseTpsBelow}
                onChange={(e) =>
                  onChangeConfig({ ...config, pauseTpsBelow: Math.max(10, Math.min(19.8, Number(e.target.value) || 17.5)) })
                }
                className="w-full bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-3 py-2 text-sm font-mono text-slate-100 outline-none"
              />
            </label>

            <label className="block space-y-1.5">
              <span className="text-xs font-medium text-slate-300">UUID الإمبراطور الوحيد (اختياري)</span>
              <input
                type="text"
                dir="ltr"
                placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
                value={config.emperorUuid}
                onChange={(e) => onChangeConfig({ ...config, emperorUuid: e.target.value.trim() })}
                className="w-full bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-3 py-2 text-sm font-mono text-slate-100 outline-none"
              />
            </label>
          </div>

          <div className="flex flex-wrap items-center gap-6 pt-2 text-xs text-slate-300">
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={config.defaultPreviewBeforeBuild}
                onChange={(e) => onChangeConfig({ ...config, defaultPreviewBeforeBuild: e.target.checked })}
                className="accent-amber-500 w-4 h-4"
              />
              <span>معاينة 3D بالجسيمات قبل البناء (/ronan confirm)</span>
            </label>

            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={config.autoRotateToPlayer}
                onChange={(e) => onChangeConfig({ ...config, autoRotateToPlayer: e.target.checked })}
                className="accent-amber-500 w-4 h-4"
              />
              <span>تدوير تلقائي حسب اتجاه نظر اللاعب</span>
            </label>

            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={config.terrainSnapPillars}
                onChange={(e) => onChangeConfig({ ...config, terrainSnapPillars: e.target.checked })}
                className="accent-amber-500 w-4 h-4"
              />
              <span>محاذاة التضاريس وأعمدة التثبيت السفلية</span>
            </label>

            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={config.turboDefault}
                onChange={(e) => onChangeConfig({ ...config, turboDefault: e.target.checked })}
                className="accent-amber-500 w-4 h-4"
              />
              <span>تفعيل وضع Turbo افتراضياً</span>
            </label>

            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={config.allowReplaceMode}
                onChange={(e) => onChangeConfig({ ...config, allowReplaceMode: e.target.checked })}
                className="accent-amber-500 w-4 h-4"
              />
              <span>السماح بوضع الاستبدال (--replace CONFIRM)</span>
            </label>
          </div>
        </section>

        {/* Host OpenAI Dual-Key & Build Instructions */}
        <section className="lg:col-span-5 bg-[#121A2B] border border-slate-800 rounded-xl p-6 space-y-4">
          <div className="flex items-center gap-2 text-slate-100 font-semibold text-base border-b border-slate-800 pb-4">
            <Terminal className="w-4 h-4 text-amber-400" />
            <h2>ربط مفتاحي OpenAI وبناء ملف JAR</h2>
          </div>

          <p className="text-xs text-slate-300 leading-relaxed">
            لحماية مفاتيحك، يقرأ البلوقن مفتاحي OpenAI مباشرة من متغيرات بيئة الخادم ولا يكتبهما داخل الكود. إذا وصل المفتاح الأول إلى حد الاستخدام أو تعطل، يتحول RONAN تلقائياً للمفتاح الثاني.
          </p>

          <div className="bg-[#0B111E] border border-slate-800 rounded-lg p-3.5 space-y-2" dir="ltr">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-mono text-slate-400">Linux / Pterodactyl Startup Env</span>
              <button
                type="button"
                onClick={() =>
                  handleCopy(
                    'export RONAN_OPENAI_PRIMARY_KEY="YOUR_KEY_1"\nexport RONAN_OPENAI_SECONDARY_KEY="YOUR_KEY_2"\ncd plugin-source && mvn -B clean package',
                    'env-cmd'
                  )
                }
                className="text-[11px] text-amber-400 hover:text-amber-300 flex items-center gap-1"
              >
                {copiedPath === 'env-cmd' ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copiedPath === 'env-cmd' ? 'Copied' : 'Copy'}</span>
              </button>
            </div>
            <pre className="text-xs font-mono text-emerald-300 overflow-x-auto leading-relaxed">
{`export RONAN_OPENAI_PRIMARY_KEY="YOUR_KEY_1"
export RONAN_OPENAI_SECONDARY_KEY="YOUR_KEY_2"
cd plugin-source && mvn -B clean package`}
            </pre>
          </div>

          <div className="space-y-1.5 text-xs text-slate-300 pt-1">
            <div className="font-semibold text-slate-100">أهم أوامر RONAN v18.0 داخل اللعبة:</div>
            <div className="font-mono text-[11px] text-amber-300">/ronan ai قصر ملكي رخام 29 --rotate auto</div>
            <div className="font-mono text-[11px] text-sky-300">/ronan autobuild medieval castle --now</div>
            <div className="font-mono text-[11px] text-emerald-300">/ronan confirm · /ronan turbo · /ronan undo · /ronan switchkey</div>
          </div>
        </section>
      </div>

      {/* Source File Inspector */}
      <section className="bg-[#121A2B] border border-slate-800 rounded-xl overflow-hidden">
        <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[480px]">
          <div className="lg:col-span-3 border-b lg:border-b-0 lg:border-l border-slate-800 bg-[#0D1424] p-3 space-y-1">
            <div className="px-2 py-1.5 text-xs font-semibold text-slate-400">ملفات مشروع RONAN v18.0 ({files.length})</div>
            {files.map((file) => {
              const active = file.path === activeFile.path;
              return (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className={`w-full text-right px-3 py-2 rounded-lg text-xs flex items-center justify-between gap-2 transition-colors ${
                    active ? 'bg-amber-500/15 text-amber-300 border border-amber-500/30' : 'text-slate-300 hover:bg-slate-800/60'
                  }`}
                >
                  <span className="flex items-center gap-2 truncate" dir="ltr">
                    <FileCode2 className="w-3.5 h-3.5 shrink-0" />
                    <span className="truncate font-mono">{file.label}</span>
                  </span>
                </button>
              );
            })}
          </div>

          <div className="lg:col-span-9 flex flex-col">
            <div className="flex items-center justify-between gap-3 px-4 py-3 border-b border-slate-800 bg-[#0F1729]" dir="ltr">
              <span className="text-xs font-mono text-slate-300 truncate">{activeFile.path}</span>
              <button
                type="button"
                onClick={() => handleCopy(activeFile.content, activeFile.path)}
                className="px-3 py-1.5 rounded-md bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs flex items-center gap-1.5 whitespace-nowrap shrink-0"
              >
                {copiedPath === activeFile.path ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copiedPath === activeFile.path ? 'تم النسخ' : 'نسخ الكود'}</span>
              </button>
            </div>
            <pre
              dir="ltr"
              className="flex-1 p-4 overflow-auto text-xs font-mono text-slate-200 leading-relaxed max-h-[520px] bg-[#090E1A]"
            >
              <code>{activeFile.content}</code>
            </pre>
          </div>
        </div>
      </section>
    </div>
  );
}
