import 'dotenv/config';
import express from 'express';
import path from 'path';
import { fileURLToPath } from 'url';
import { GoogleGenAI, Type } from '@google/genai';
import { compilePrimitivesToBlueprint, type AiPrimitive, type OnlineBlueprintHit } from './src/shared/blueprintTypes.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const app = express();
app.use(express.json({ limit: '2mb' }));

const PORT = Number(process.env.PORT || 3000);

function getGeminiClient(): GoogleGenAI | null {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey || !apiKey.trim()) return null;
  return new GoogleGenAI({
    apiKey: apiKey.trim(),
    httpOptions: {
      headers: {
        'User-Agent': 'aistudio-build',
      },
    },
  });
}

function normalizeLocalSearchTerms(prompt: string): string {
  const lower = prompt.toLowerCase();
  const map: Array<[string, string]> = [
    ['قلعة', 'castle'],
    ['قصر', 'palace'],
    ['ناطحة سحاب', 'skyscraper'],
    ['برج', 'tower'],
    ['مسجد', 'mosque'],
    ['معبد', 'temple'],
    ['جسر', 'bridge'],
    ['هرم', 'pyramid'],
    ['ملعب', 'stadium'],
    ['مدينة', 'city'],
    ['سفينة', 'ship'],
    ['قرية', 'village'],
    ['حديث', 'modern'],
    ['ملكي', 'royal'],
    ['أسطوري', 'epic'],
  ];
  let out = lower;
  for (const [ar, en] of map) {
    out = out.replaceAll(ar, en);
  }
  const cleaned = out.replace(/[^a-z0-9\s-]/g, ' ').replace(/\s+/g, ' ').trim();
  return cleaned || 'epic castle';
}

// Live online Modrinth + GitHub schematic search proxy
app.get('/api/architect/search-online', async (req, res) => {
  const rawQ = String(req.query.q ?? '').trim();
  if (rawQ.length < 2) {
    res.status(400).json({ error: 'يرجى كتابة كلمة بحث من حرفين على الأقل.' });
    return;
  }

  const normalizedQ = normalizeLocalSearchTerms(rawQ);
  const results: OnlineBlueprintHit[] = [];

  try {
    const modrinthUrl = `https://api.modrinth.com/v2/search?query=${encodeURIComponent(normalizedQ)}&limit=8`;
    const mrResp = await fetch(modrinthUrl, {
      headers: { 'User-Agent': 'RoyalEmpireRONAN/18.0 (Architect Studio)' },
      signal: AbortSignal.timeout(10000),
    });

    if (mrResp.ok) {
      const mrData = (await mrResp.json()) as {
        hits?: Array<{ project_id: string; slug: string; title: string; description: string }>;
      };
      const topHits = (mrData.hits ?? []).slice(0, 5);

      await Promise.all(
        topHits.map(async (hit) => {
          const formats = new Set<string>();
          let directDownloadUrl: string | undefined;
          let fileName: string | undefined;
          let sizeBytes: number | undefined;

          try {
            const verResp = await fetch(`https://api.modrinth.com/v2/project/${hit.project_id}/version`, {
              headers: { 'User-Agent': 'RoyalEmpireRONAN/18.0' },
              signal: AbortSignal.timeout(6000),
            });
            if (verResp.ok) {
              const versions = (await verResp.json()) as Array<{
                files?: Array<{ filename: string; url: string; size?: number }>;
              }>;
              for (const v of versions.slice(0, 3)) {
                for (const f of v.files ?? []) {
                  const low = f.filename.toLowerCase();
                  if (low.endsWith('.schem')) formats.add('.schem');
                  if (low.endsWith('.litematic')) formats.add('.litematic');
                  if (low.endsWith('.zip')) formats.add('.zip');
                  if (!directDownloadUrl && (low.endsWith('.schem') || low.endsWith('.litematic') || low.endsWith('.zip'))) {
                    directDownloadUrl = f.url;
                    fileName = f.filename;
                    sizeBytes = f.size;
                  }
                }
              }
            }
          } catch {
            // Keep basic project hit even if version inspect times out
          }

          results.push({
            source: 'Modrinth',
            id: hit.project_id,
            title: hit.title,
            description: hit.description || 'مشروع على Modrinth',
            pageUrl: `https://modrinth.com/project/${hit.slug || hit.project_id}`,
            formats: formats.size > 0 ? Array.from(formats) : ['World / Pack'],
            directDownloadUrl,
            fileName,
            sizeBytes,
            ronanCommand: `/ronan fetch ${hit.project_id}`,
          });
        })
      );
    }
  } catch (err) {
    console.warn('Modrinth search warning:', err);
  }

  try {
    const ghQuery = `${normalizedQ} minecraft schematic`;
    const ghResp = await fetch(
      `https://api.github.com/search/repositories?q=${encodeURIComponent(ghQuery)}&sort=stars&per_page=4`,
      {
        headers: {
          Accept: 'application/vnd.github+json',
          'User-Agent': 'RoyalEmpireRONAN/18.0',
        },
        signal: AbortSignal.timeout(8000),
      }
    );
    if (ghResp.ok) {
      const ghData = (await ghResp.json()) as {
        items?: Array<{ full_name: string; html_url: string; description: string | null }>;
      };
      for (const repo of (ghData.items ?? []).slice(0, 4)) {
        results.push({
          source: 'GitHub',
          id: repo.full_name,
          title: repo.full_name,
          description: repo.description || 'مستودع مخططات ماين كرافت على GitHub',
          pageUrl: repo.html_url,
          formats: ['.schem', '.litematic'],
          ronanCommand: `/ronan autobuild ${normalizedQ}`,
        });
      }
    }
  } catch (err) {
    console.warn('GitHub search warning:', err);
  }

  res.json({
    query: rawQ,
    normalizedQuery: normalizedQ,
    count: results.length,
    results,
  });
});

// Server-side AI Multi-Stage Blueprint Generator
app.post('/api/architect/generate', async (req, res) => {
  const prompt = String(req.body?.prompt ?? '').trim();
  if (prompt.length < 2 || prompt.length > 300) {
    res.status(400).json({ error: 'اكتب وصفاً واضحاً للمبنى بين 2 و 300 حرف.' });
    return;
  }

  const ai = getGeminiClient();
  if (!ai) {
    res.status(503).json({
      error: 'خدمة الذكاء الاصطناعي على الخادم غير مهيأة بمفتاح GEMINI_API_KEY حالياً. يمكنك استخدام البحث المباشر أو التصاميم الجاهزة.',
    });
    return;
  }

  try {
    const response = await ai.models.generateContent({
      model: 'gemini-4-hydrogen',
      contents: `Design a monumental, visually stunning Minecraft architectural blueprint for: "${prompt}".
Decompose the build into 10 to 24 geometric primitives across 4 construction stages:
- stage 1: Foundation, base terraces, ground plinths (POLISHED_DEEPSLATE, STONE_BRICKS, SANDSTONE, SMOOTH_QUARTZ)
- stage 2: Primary structural walls, towers, arches, domes, roofs (SMOOTH_QUARTZ, STONE_BRICKS, GOLD_BLOCK, POLISHED_BLACKSTONE, QUARTZ_PILLAR)
- stage 3: Architectural trim, stained glass windows, battlements, rings (CYAN_STAINED_GLASS, LIGHT_BLUE_STAINED_GLASS, GOLD_BLOCK)
- stage 4: Dramatic lighting, spires, beacons, lanterns (SEA_LANTERN, GLOWSTONE, LANTERN)

Keep dimensions compact and dramatic: total footprint around 16..30 width/length, height 14..36, dx/dz within -10..24, dy >= 0.`,
      config: {
        systemInstruction:
          'You are RONAN v18.0 Master Minecraft Architect. Always return valid JSON matching the requested schema with rich multi-stage architectural symmetry.',
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            titleAr: { type: Type.STRING, description: 'Arabic title of the legendary building' },
            fileName: { type: Type.STRING, description: 'Safe lowercase filename ending in .schem' },
            style: { type: Type.STRING, description: 'Architecture style identifier' },
            summaryAr: { type: Type.STRING, description: 'Short 1-2 sentence Arabic architectural description' },
            searchQuery: { type: Type.STRING, description: 'English query for Modrinth/GitHub search' },
            primitives: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  shape: {
                    type: Type.STRING,
                    description: 'One of BOX, HOLLOW_BOX, CYLINDER, DOME, PYRAMID, ARCH, SPIRE, RING',
                  },
                  stage: { type: Type.INTEGER, description: '1, 2, 3, or 4' },
                  dx: { type: Type.INTEGER },
                  dy: { type: Type.INTEGER },
                  dz: { type: Type.INTEGER },
                  w: { type: Type.INTEGER },
                  h: { type: Type.INTEGER },
                  l: { type: Type.INTEGER },
                  material: { type: Type.STRING, description: 'Uppercase Bukkit Material name' },
                },
                required: ['shape', 'stage', 'dx', 'dy', 'dz', 'w', 'h', 'l', 'material'],
              },
            },
          },
          required: ['titleAr', 'fileName', 'style', 'summaryAr', 'searchQuery', 'primitives'],
        },
      },
    });

    const jsonText = (response.text ?? '').trim();
    if (!jsonText) {
      res.status(502).json({ error: 'عاد نموذج الذكاء الاصطناعي برد فارغ.' });
      return;
    }

    const parsed = JSON.parse(jsonText) as {
      titleAr: string;
      fileName: string;
      style: string;
      summaryAr: string;
      searchQuery: string;
      primitives: AiPrimitive[];
    };

    const safeFileName =
      parsed.fileName
        .toLowerCase()
        .replace(/[^a-z0-9._-]/g, '-')
        .replace(/^-+|-+$/g, '') || `ronan-ai-${Date.now()}.schem`;

    const blueprint = compilePrimitivesToBlueprint({
      id: `ai-${Date.now()}`,
      fileName: safeFileName.endsWith('.schem') ? safeFileName : `${safeFileName}.schem`,
      titleAr: parsed.titleAr || 'تصميم RONAN الذكي',
      style: parsed.style || 'custom',
      primitives: parsed.primitives ?? [],
      sourceLabel: 'AI Staged Architect',
      aiSummaryAr: parsed.summaryAr,
      ronanCommands: [
        '/ronan turbo on',
        `/ronan ai ${prompt}`,
        `/ronan autobuild ${parsed.searchQuery}`,
      ],
    });

    res.json({ blueprint });
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'AI generation failed';
    console.error('AI architect error:', msg);
    res.status(500).json({ error: `تعذّر توليد المخطط بالذكاء الاصطناعي: ${msg}` });
  }
});

async function startServer() {
  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`RONAN v18 Studio server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
