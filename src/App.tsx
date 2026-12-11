import { useState } from 'react';
import {
  Check,
  Copy,
  Download,
  ExternalLink,
  Globe,
  Layers,
  Loader2,
  Search,
  Sparkles,
} from 'lucide-react';
import { PluginWorkbench } from './components/PluginWorkbench';
import { VoxelStageViewport } from './components/VoxelStageViewport';
import { DEFAULT_PLUGIN_CONFIG, type PluginConfigState } from './plugin/ronanBundleMeta';
import {
  LEGENDARY_PRESETS,
  STAGES_META,
  type BlueprintModel,
  type OnlineBlueprintHit,
} from './shared/blueprintTypes';
import { buildRonanV18ZipBlob } from './utils/pluginZipExporter';
import { exportBlueprintToSpongeSchem, triggerBlobDownload } from './utils/schemExporter';

type WorkspaceTab = 'architect' | 'online' | 'plugin';

export default function App() {
  const [activeTab, setActiveTab] = useState<WorkspaceTab>('architect');
  const [blueprint, setBlueprint] = useState<BlueprintModel>(LEGENDARY_PRESETS[0]);
  const [promptInput, setPromptInput] = useState<string>('');
  const [isGenerating, setIsGenerating] = useState<boolean>(false);
  const [aiError, setAiError] = useState<string | null>(null);

  const [onlineQuery, setOnlineQuery] = useState<string>('medieval castle');
  const [onlineResults, setOnlineResults] = useState<OnlineBlueprintHit[]>([]);
  const [isSearchingOnline, setIsSearchingOnline] = useState<boolean>(false);
  const [onlineError, setOnlineError] = useState<string | null>(null);
  const [hasSearchedOnline, setHasSearchedOnline] = useState<boolean>(false);

  const [pluginConfig, setPluginConfig] = useState<PluginConfigState>(DEFAULT_PLUGIN_CONFIG);
  const [isExportingZip, setIsExportingZip] = useState<boolean>(false);
  const [copiedCmd, setCopiedCmd] = useState<string | null>(null);

  const handleGenerateAiBlueprint = async (e: React.FormEvent) => {
    e.preventDefault();
    const clean = promptInput.trim();
    if (clean.length < 2) return;
    setIsGenerating(true);
    setAiError(null);
    try {
      const resp = await fetch('/api/architect/generate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ prompt: clean }),
      });
      const data = (await resp.json()) as { blueprint?: BlueprintModel; error?: string };
      if (!resp.ok || !data.blueprint) {
        throw new Error(data.error || `HTTP ${resp.status}`);
      }
      setBlueprint(data.blueprint);
      setActiveTab('architect');
    } catch (err) {
      setAiError(err instanceof Error ? err.message : 'تعذّر توليد التصميم.');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleSearchOnline = async (e?: React.FormEvent) => {
    e?.preventDefault();
    const clean = onlineQuery.trim();
    if (clean.length < 2) return;
    setIsSearchingOnline(true);
    setOnlineError(null);
    setHasSearchedOnline(true);
    try {
      const resp = await fetch(`/api/architect/search-online?q=${encodeURIComponent(clean)}`);
      const data = (await resp.json()) as { results?: OnlineBlueprintHit[]; error?: string };
      if (!resp.ok) {
        throw new Error(data.error || `HTTP ${resp.status}`);
      }
      setOnlineResults(data.results ?? []);
    } catch (err) {
      setOnlineError(err instanceof Error ? err.message : 'تعذّر الاتصال بمصادر الإنترنت.');
    } finally {
      setIsSearchingOnline(false);
    }
  };

  const handleDownloadSchem = () => {
    const blob = exportBlueprintToSpongeSchem(blueprint);
    const fname = blueprint.fileName.endsWith('.schem') ? blueprint.fileName : `${blueprint.fileName}.schem`;
    triggerBlobDownload(blob, fname);
  };

  const handleDownloadPluginZip = async () => {
    setIsExportingZip(true);
    try {
      const zipBlob = await buildRonanV18ZipBlob(pluginConfig);
      triggerBlobDownload(zipBlob, 'RoyalEmpireRONAN-v18.0-Source.zip');
    } finally {
      setIsExportingZip(false);
    }
  };

  const copyCommand = async (cmd: string) => {
    try {
      await navigator.clipboard.writeText(cmd);
      setCopiedCmd(cmd);
      window.setTimeout(() => setCopiedCmd(null), 1600);
    } catch {
      // Ignore clipboard failures
    }
  };

  const paletteEntries = Object.entries(blueprint.paletteCounts)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 8);

  return (
    <div className="min-h-screen bg-[#0B111E] text-slate-100 flex flex-col">
      {/* Strict 3-Zone Top Bar */}
      <header className="border-b border-slate-800 bg-[#0B111E]">
        <div className="max-w-[1400px] mx-auto px-6 py-4 flex items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('architect');
            }}
            className="text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0"
          >
            RONAN Architect
          </a>

          <nav className="flex items-center gap-6 text-sm font-medium overflow-x-auto">
            <button
              type="button"
              onClick={() => setActiveTab('architect')}
              className={`pb-1 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === 'architect'
                  ? 'border-amber-500 text-white'
                  : 'border-transparent text-slate-400 hover:text-slate-100'
              }`}
            >
              الاستوديو والمراحل
            </button>
            <button
              type="button"
              onClick={() => {
                setActiveTab('online');
                if (!hasSearchedOnline) handleSearchOnline();
              }}
              className={`pb-1 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === 'online'
                  ? 'border-amber-500 text-white'
                  : 'border-transparent text-slate-400 hover:text-slate-100'
              }`}
            >
              جلب من الإنترنت
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('plugin')}
              className={`pb-1 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === 'plugin'
                  ? 'border-amber-500 text-white'
                  : 'border-transparent text-slate-400 hover:text-slate-100'
              }`}
            >
              ملفات البلوقن والمفاتيح
            </button>
          </nav>

          <button
            type="button"
            onClick={handleDownloadPluginZip}
            disabled={isExportingZip}
            className="px-4 py-2 rounded-lg bg-amber-500 hover:bg-amber-400 disabled:opacity-60 text-slate-950 text-xs font-semibold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="w-4 h-4" />
            <span>{isExportingZip ? 'جاري الضغط...' : 'تحميل البلوقن v18 ZIP'}</span>
          </button>
        </div>
      </header>

      <main className="flex-1 max-w-[1400px] w-full mx-auto px-6 py-8 space-y-8">
        {activeTab === 'architect' && (
          <>
            {/* Hero Prompt & Presets Bar */}
            <section className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
              <div className="lg:col-span-7 bg-[#121A2B] border border-slate-800 rounded-xl p-6 flex flex-col justify-between gap-5">
                <div className="space-y-2">
                  <h1 className="text-2xl lg:text-3xl font-bold text-white" style={{ textWrap: 'balance' }}>
                    نظام البناء الذكي المرحلي RONAN v18.0
                  </h1>
                  <p className="text-sm text-slate-300 leading-relaxed max-w-2xl">
                    صمّم صروحاً أسطورية بالذكاء الاصطناعي أو اجلب مخططات جاهزة من الإنترنت بصيغتي{' '}
                    <span className="font-mono text-amber-300">.schem</span> و{' '}
                    <span className="font-mono text-amber-300">.litematic</span>، مع تقسيم تلقائي إلى 4 مراحل وبناء سريع محمي الأداء.
                  </p>
                </div>

                <form onSubmit={handleGenerateAiBlueprint} className="flex flex-col sm:flex-row gap-3">
                  <input
                    type="text"
                    value={promptInput}
                    onChange={(e) => setPromptInput(e.target.value)}
                    placeholder="اكتب وصف المبنى الأسطوري (مثال: قلعة ملكية بـ 4 أبراج وقبة ذهبية)..."
                    className="flex-1 bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-4 py-2.5 text-sm text-slate-100 placeholder:text-slate-500 outline-none"
                  />
                  <button
                    type="submit"
                    disabled={isGenerating || promptInput.trim().length < 2}
                    className="px-5 py-2.5 rounded-lg bg-amber-500 hover:bg-amber-400 disabled:opacity-50 text-slate-950 text-sm font-semibold flex items-center justify-center gap-2 transition-colors whitespace-nowrap shrink-0"
                  >
                    {isGenerating ? <Loader2 className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
                    <span>{isGenerating ? 'جاري التصميم...' : 'توليد 4 مراحل'}</span>
                  </button>
                </form>

                {aiError && (
                  <div className="text-xs text-red-300 bg-red-950/50 border border-red-800/70 rounded-lg px-3.5 py-2.5">
                    {aiError}
                  </div>
                )}
              </div>

              <div className="lg:col-span-5 bg-[#121A2B] border border-slate-800 rounded-xl p-6 flex flex-col justify-between gap-4">
                <div className="flex items-center justify-between">
                  <h2 className="text-sm font-semibold text-slate-200">نماذج أسطورية جاهزة للمعاينة والتصدير</h2>
                  <button
                    type="button"
                    onClick={handleDownloadSchem}
                    className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-100 text-xs font-medium flex items-center gap-1.5 whitespace-nowrap shrink-0"
                  >
                    <Download className="w-3.5 h-3.5 text-amber-400" />
                    <span>تصدير .schem</span>
                  </button>
                </div>

                <div className="space-y-2">
                  {LEGENDARY_PRESETS.map((preset) => {
                    const selected = preset.id === blueprint.id;
                    return (
                      <button
                        key={preset.id}
                        type="button"
                        onClick={() => setBlueprint(preset)}
                        className={`w-full text-right px-4 py-3 rounded-lg border transition-colors flex items-center justify-between gap-3 ${
                          selected
                            ? 'bg-amber-500/10 border-amber-500/50 text-white'
                            : 'bg-[#0B111E] border-slate-800 text-slate-300 hover:border-slate-700'
                        }`}
                      >
                        <div>
                          <div className="text-sm font-semibold">{preset.titleAr}</div>
                          <div className="text-xs text-slate-400 flex items-center gap-2 mt-0.5">
                            <span className="font-mono">{preset.width}×{preset.height}×{preset.length}</span>
                            <span aria-hidden="true">·</span>
                            <span className="font-mono">{preset.blocks.length.toLocaleString()} بلوك</span>
                          </div>
                        </div>
                        <span className="text-xs font-mono text-amber-400 shrink-0">4 مراحل</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            </section>

            {/* 3D Interactive Stage Viewport */}
            <VoxelStageViewport blueprint={blueprint} />

            {/* 4-Stage Breakdown & Commands */}
            <section className="grid grid-cols-1 lg:grid-cols-12 gap-6">
              <div className="lg:col-span-7 bg-[#121A2B] border border-slate-800 rounded-xl p-6 space-y-4">
                <div className="flex items-center gap-2 text-base font-semibold text-white">
                  <Layers className="w-4 h-4 text-amber-400" />
                  <h2>توزيع المراحل الأربعة والمواد</h2>
                </div>

                {blueprint.aiSummaryAr && <p className="text-xs text-slate-300 leading-relaxed">{blueprint.aiSummaryAr}</p>}

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  {STAGES_META.map((stage) => {
                    const count = blueprint.stageCounts[stage.id] ?? 0;
                    const pct = blueprint.blocks.length > 0 ? Math.round((count * 100) / blueprint.blocks.length) : 0;
                    return (
                      <div key={stage.id} className="bg-[#0B111E] border border-slate-800 rounded-lg p-3.5 space-y-2">
                        <div className="flex items-center justify-between text-xs">
                          <span className="font-semibold text-slate-100">
                            {stage.id}. {stage.titleAr}
                          </span>
                          <span className="font-mono text-slate-300">{count.toLocaleString()}</span>
                        </div>
                        <div className="w-full h-1.5 bg-slate-800 rounded-full overflow-hidden">
                          <div
                            className="h-full rounded-full"
                            style={{ width: `${Math.max(4, pct)}%`, backgroundColor: stage.colorHex }}
                          />
                        </div>
                      </div>
                    );
                  })}
                </div>

                <div className="pt-2">
                  <div className="text-xs font-medium text-slate-400 mb-2">أكثر الكتل استخداماً في المخطط</div>
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
                    {paletteEntries.map(([mat, cnt]) => (
                      <div key={mat} className="bg-[#0B111E] border border-slate-800 rounded-md px-3 py-2 flex items-center justify-between gap-2">
                        <span className="font-mono text-[11px] text-slate-300 truncate" dir="ltr">
                          {mat.toLowerCase()}
                        </span>
                        <span className="font-mono text-amber-400 shrink-0">{cnt}</span>
                      </div>
                    ))}
                  </div>
                </div>
              </div>

              <div className="lg:col-span-5 bg-[#121A2B] border border-slate-800 rounded-xl p-6 space-y-4">
                <h2 className="text-base font-semibold text-white">أوامر التشغيل داخل السيرفر</h2>
                <p className="text-xs text-slate-400 leading-relaxed">
                  انقل ملف <span className="font-mono text-slate-200">{blueprint.fileName}</span> إلى مجلد{' '}
                  <span className="font-mono text-slate-200">plugins/RoyalEmpireRONAN/schematics/</span> أو نفّذ أوامر الذكاء الاصطناعي مباشرة:
                </p>
                <div className="space-y-2" dir="ltr">
                  {[...blueprint.ronanCommands, `/ronan buildfile ${blueprint.fileName}`].map((cmd) => (
                    <div
                      key={cmd}
                      className="bg-[#0B111E] border border-slate-800 rounded-lg px-3.5 py-2.5 flex items-center justify-between gap-3"
                    >
                      <code className="text-xs font-mono text-emerald-300 truncate">{cmd}</code>
                      <button
                        type="button"
                        onClick={() => copyCommand(cmd)}
                        className="text-slate-400 hover:text-white shrink-0"
                        aria-label="نسخ الأمر"
                      >
                        {copiedCmd === cmd ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            </section>
          </>
        )}

        {activeTab === 'online' && (
          <section className="space-y-6">
            <div className="bg-[#121A2B] border border-slate-800 rounded-xl p-6 space-y-4">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div>
                  <h1 className="text-xl font-bold text-white flex items-center gap-2">
                    <Globe className="w-5 h-5 text-amber-400" />
                    <span>البحث المباشر عن المباني الجاهزة من الإنترنت</span>
                  </h1>
                  <p className="text-xs text-slate-400 mt-1">
                    يتصل مباشرة بواجهات Modrinth و GitHub للعثور على مخططات{' '}
                    <span className="font-mono text-slate-200">.schem</span> و{' '}
                    <span className="font-mono text-slate-200">.litematic</span> حقيقية قابلة للاستيراد الفوري.
                  </p>
                </div>
              </div>

              <form onSubmit={handleSearchOnline} className="flex flex-col sm:flex-row gap-3">
                <input
                  type="text"
                  value={onlineQuery}
                  onChange={(e) => setOnlineQuery(e.target.value)}
                  placeholder="ابحث بالعربية أو الإنجليزية: castle, palace, skyscraper, mosque..."
                  className="flex-1 bg-[#0B111E] border border-slate-700 focus:border-amber-500 rounded-lg px-4 py-2.5 text-sm text-slate-100 outline-none"
                />
                <button
                  type="submit"
                  disabled={isSearchingOnline}
                  className="px-5 py-2.5 rounded-lg bg-amber-500 hover:bg-amber-400 disabled:opacity-60 text-slate-950 text-sm font-semibold flex items-center justify-center gap-2 whitespace-nowrap shrink-0"
                >
                  {isSearchingOnline ? <Loader2 className="w-4 h-4 animate-spin" /> : <Search className="w-4 h-4" />}
                  <span>بحث مباشر</span>
                </button>
              </form>

              {onlineError && (
                <div className="text-xs text-red-300 bg-red-950/50 border border-red-800/70 rounded-lg px-4 py-3">
                  {onlineError}
                </div>
              )}
            </div>

            {isSearchingOnline ? (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {[1, 2, 3, 4].map((n) => (
                  <div key={n} className="h-36 bg-[#121A2B] border border-slate-800 rounded-xl p-5 animate-pulse" />
                ))}
              </div>
            ) : onlineResults.length === 0 ? (
              <div className="bg-[#121A2B] border border-slate-800 rounded-xl p-10 text-center space-y-2">
                <div className="text-sm font-semibold text-slate-200">لا توجد نتائج مطابقة حالياً</div>
                <div className="text-xs text-slate-400">جرّب كلمات إنجليزية شائعة مثل: castle أو city أو temple أو spawn.</div>
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {onlineResults.map((hit) => (
                  <article
                    key={`${hit.source}-${hit.id}`}
                    className="bg-[#121A2B] border border-slate-800 rounded-xl p-5 flex flex-col justify-between gap-4"
                  >
                    <div className="space-y-1.5">
                      <div className="flex items-center justify-between gap-3">
                        <h3 className="text-base font-semibold text-white truncate">{hit.title}</h3>
                        <a
                          href={hit.pageUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="text-xs text-amber-400 hover:text-amber-300 flex items-center gap-1 shrink-0"
                        >
                          <span>المصدر</span>
                          <ExternalLink className="w-3.5 h-3.5" />
                        </a>
                      </div>
                      <div className="text-xs text-slate-400 flex items-center gap-2">
                        <span>{hit.source}</span>
                        <span aria-hidden="true">·</span>
                        <span className="font-mono">{hit.formats.join(' / ')}</span>
                        {hit.sizeBytes ? (
                          <>
                            <span aria-hidden="true">·</span>
                            <span className="font-mono">{Math.round(hit.sizeBytes / 1024)} KB</span>
                          </>
                        ) : null}
                      </div>
                      <p className="text-xs text-slate-300 line-clamp-2 pt-1">{hit.description}</p>
                    </div>

                    <div className="flex items-center justify-between gap-2 pt-2 border-t border-slate-800" dir="ltr">
                      <code className="text-[11px] font-mono text-emerald-300 truncate">{hit.ronanCommand}</code>
                      <div className="flex items-center gap-2 shrink-0">
                        {hit.directDownloadUrl && (
                          <a
                            href={hit.directDownloadUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 text-slate-200 text-[11px] flex items-center gap-1"
                          >
                            <Download className="w-3 h-3" />
                            <span>تنزيل</span>
                          </a>
                        )}
                        <button
                          type="button"
                          onClick={() => copyCommand(hit.ronanCommand)}
                          className="px-2.5 py-1 rounded bg-amber-500/15 hover:bg-amber-500/25 text-amber-300 text-[11px] flex items-center gap-1"
                        >
                          {copiedCmd === hit.ronanCommand ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                          <span>نسخ الأمر</span>
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        )}

        {activeTab === 'plugin' && (
          <PluginWorkbench
            config={pluginConfig}
            onChangeConfig={setPluginConfig}
            onDownloadZip={handleDownloadPluginZip}
            isExportingZip={isExportingZip}
          />
        )}
      </main>
    </div>
  );
}
