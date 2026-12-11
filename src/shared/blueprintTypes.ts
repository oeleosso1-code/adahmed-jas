export type BuildStageId = 1 | 2 | 3 | 4;

export interface StageMeta {
  id: BuildStageId;
  titleAr: string;
  titleEn: string;
  colorHex: string;
}

export const STAGES_META: StageMeta[] = [
  { id: 1, titleAr: 'الأساسات والأرضية', titleEn: 'Foundation & Base', colorHex: '#F59E0B' },
  { id: 2, titleAr: 'الهيكل والجدران والأسقف', titleEn: 'Primary Structure', colorHex: '#3B82F6' },
  { id: 3, titleAr: 'التفاصيل والواجهات', titleEn: 'Architectural Details', colorHex: '#A855F7' },
  { id: 4, titleAr: 'الإضاءة واللمسات النهائية', titleEn: 'Lighting & Accents', colorHex: '#22C55E' },
];

export type PrimitiveShape =
  | 'BOX'
  | 'HOLLOW_BOX'
  | 'CYLINDER'
  | 'DOME'
  | 'PYRAMID'
  | 'ARCH'
  | 'SPIRE'
  | 'RING';

export interface AiPrimitive {
  shape: PrimitiveShape;
  stage: BuildStageId;
  dx: number;
  dy: number;
  dz: number;
  w: number;
  h: number;
  l: number;
  material: string;
}

export interface VoxelBlock {
  x: number;
  y: number;
  z: number;
  material: string;
  stage: BuildStageId;
}

export interface BlueprintModel {
  id: string;
  fileName: string;
  titleAr: string;
  style: string;
  width: number;
  height: number;
  length: number;
  blocks: VoxelBlock[];
  paletteCounts: Record<string, number>;
  stageCounts: Record<BuildStageId, number>;
  ronanCommands: string[];
  sourceLabel: string;
  aiSummaryAr?: string;
}

export interface OnlineBlueprintHit {
  source: 'Modrinth' | 'GitHub';
  id: string;
  title: string;
  description: string;
  pageUrl: string;
  formats: string[];
  directDownloadUrl?: string;
  fileName?: string;
  sizeBytes?: number;
  ronanCommand: string;
}

export const MATERIAL_COLORS: Record<string, { color: string; emissive?: string; transparent?: boolean; opacity?: number }> = {
  SMOOTH_QUARTZ: { color: '#EEEBE3' },
  QUARTZ_BLOCK: { color: '#EAE6DD' },
  QUARTZ_PILLAR: { color: '#E2DDD3' },
  POLISHED_DEEPSLATE: { color: '#3B3E47' },
  DEEPSLATE_BRICKS: { color: '#454852' },
  STONE_BRICKS: { color: '#7D7F82' },
  STONE_BRICK_WALL: { color: '#747679' },
  POLISHED_BLACKSTONE: { color: '#2B272E' },
  GOLD_BLOCK: { color: '#F6C634' },
  DIAMOND_BLOCK: { color: '#5AE4E8' },
  EMERALD_BLOCK: { color: '#2EC866' },
  SEA_LANTERN: { color: '#A8EFE9', emissive: '#64DFD6' },
  GLOWSTONE: { color: '#FCD475', emissive: '#D49B2A' },
  LANTERN: { color: '#FFA73B', emissive: '#D97706' },
  LIGHT_BLUE_STAINED_GLASS: { color: '#6BB8F2', transparent: true, opacity: 0.62 },
  CYAN_STAINED_GLASS: { color: '#3EA3B5', transparent: true, opacity: 0.64 },
  CYAN_STAINED_GLASS_PANE: { color: '#4BB4C7', transparent: true, opacity: 0.65 },
  GLASS: { color: '#CFE8F5', transparent: true, opacity: 0.52 },
  SANDSTONE: { color: '#DFCD9A' },
  OAK_PLANKS: { color: '#A47D4E' },
  CHERRY_PLANKS: { color: '#E0A3B0' },
  PRISMARINE_BRICKS: { color: '#4EA294' },
  COPPER_BLOCK: { color: '#C16B4F' },
  DARK_OAK_PLANKS: { color: '#4C331D' },
};

export function getMaterialVisual(mat: string): { color: string; emissive?: string; transparent?: boolean; opacity?: number } {
  const key = mat.replace(/^minecraft:/i, '').toUpperCase();
  return MATERIAL_COLORS[key] ?? { color: '#94A3B8' };
}

function matchesPrimitive(shape: PrimitiveShape, x: number, y: number, z: number, w: number, h: number, l: number): boolean {
  const cx = (w - 1) / 2;
  const cz = (l - 1) / 2;
  const rx = Math.max(0.5, w / 2);
  const rz = Math.max(0.5, l / 2);
  const nx = (x - cx) / rx;
  const nz = (z - cz) / rz;
  const radial = Math.hypot(nx, nz);

  switch (shape) {
    case 'BOX':
      return true;
    case 'HOLLOW_BOX':
      return x === 0 || x === w - 1 || z === 0 || z === l - 1 || y === 0 || y === h - 1;
    case 'CYLINDER':
      return radial <= 1.0 && (radial >= 0.72 || y === 0 || y === h - 1);
    case 'DOME': {
      const ny = y / Math.max(1, h);
      const d = nx * nx + ny * ny + nz * nz;
      return d <= 1.05 && d >= 0.64;
    }
    case 'PYRAMID': {
      const progress = y / Math.max(1, h);
      const bound = Math.max(0.05, 1.0 - progress);
      return Math.abs(nx) <= bound && Math.abs(nz) <= bound && (Math.abs(nx) >= bound - 0.28 || Math.abs(nz) >= bound - 0.28 || y === h - 1);
    }
    case 'ARCH': {
      const normX = Math.abs(nx);
      const archY = Math.sqrt(Math.max(0, 1 - normX * normX)) * (h - 1);
      return y >= archY - 1 && (z === 0 || z === l - 1 || y === h - 1);
    }
    case 'SPIRE':
      return radial <= Math.max(0.16, 1.0 - y / Math.max(1, h));
    case 'RING':
      return y === 0 && radial <= 1.0 && radial >= 0.68;
    default:
      return true;
  }
}

export function compilePrimitivesToBlueprint(params: {
  id: string;
  fileName: string;
  titleAr: string;
  style: string;
  primitives: AiPrimitive[];
  ronanCommands: string[];
  sourceLabel: string;
  aiSummaryAr?: string;
}): BlueprintModel {
  const occupied = new Map<string, VoxelBlock>();
  let minX = Infinity;
  let minY = Infinity;
  let minZ = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  let maxZ = -Infinity;

  for (const prim of params.primitives) {
    const w = Math.max(1, Math.min(44, Math.round(prim.w)));
    const h = Math.max(1, Math.min(48, Math.round(prim.h)));
    const l = Math.max(1, Math.min(44, Math.round(prim.l)));
    const stage: BuildStageId = prim.stage === 1 || prim.stage === 2 || prim.stage === 3 || prim.stage === 4 ? prim.stage : 2;
    const mat = prim.material.replace(/^minecraft:/i, '').toUpperCase();

    for (let x = 0; x < w; x++) {
      for (let y = 0; y < h; y++) {
        for (let z = 0; z < l; z++) {
          if (!matchesPrimitive(prim.shape, x, y, z, w, h, l)) continue;
          const wx = Math.round(prim.dx) + x;
          const wy = Math.round(prim.dy) + y;
          const wz = Math.round(prim.dz) + z;
          if (wy < 0) continue;
          minX = Math.min(minX, wx);
          minY = Math.min(minY, wy);
          minZ = Math.min(minZ, wz);
          maxX = Math.max(maxX, wx);
          maxY = Math.max(maxY, wy);
          maxZ = Math.max(maxZ, wz);
          occupied.set(`${wx},${wy},${wz}`, { x: wx, y: wy, z: wz, material: mat, stage });
        }
      }
    }
  }

  if (occupied.size === 0) {
    minX = 0; minY = 0; minZ = 0; maxX = 0; maxY = 0; maxZ = 0;
  }

  const normalized: VoxelBlock[] = [];
  const paletteCounts: Record<string, number> = {};
  const stageCounts: Record<BuildStageId, number> = { 1: 0, 2: 0, 3: 0, 4: 0 };

  for (const b of occupied.values()) {
    const nb: VoxelBlock = {
      x: b.x - minX,
      y: b.y - minY,
      z: b.z - minZ,
      material: b.material,
      stage: b.stage,
    };
    normalized.push(nb);
    paletteCounts[nb.material] = (paletteCounts[nb.material] ?? 0) + 1;
    stageCounts[nb.stage]++;
  }

  // Sort strictly by Stage -> Y -> Z -> X for realistic multi-stage 3D playback
  normalized.sort((a, b) => a.stage - b.stage || a.y - b.y || a.z - b.z || a.x - b.x);

  return {
    id: params.id,
    fileName: params.fileName,
    titleAr: params.titleAr,
    style: params.style,
    width: Math.max(1, maxX - minX + 1),
    height: Math.max(1, maxY - minY + 1),
    length: Math.max(1, maxZ - minZ + 1),
    blocks: normalized.slice(0, 18000),
    paletteCounts,
    stageCounts,
    ronanCommands: params.ronanCommands,
    sourceLabel: params.sourceLabel,
    aiSummaryAr: params.aiSummaryAr,
  };
}

export const LEGENDARY_PRESETS: BlueprintModel[] = [
  compilePrimitivesToBlueprint({
    id: 'preset-citadel',
    fileName: 'royal-imperial-citadel.schem',
    titleAr: 'القلعة الإمبراطورية الملكية',
    style: 'citadel',
    sourceLabel: 'RONAN Legendary Preset',
    ronanCommands: ['/ronan turbo on', '/ronan ai ابنِ لي قلعة إمبراطورية ملكية مع 4 أبراج وقبة ذهبية'],
    aiSummaryAr: 'حصن ملكي رباعي الأبراج مع قبة ذهبية مركزية ونوافذ زجاجية وإضاءة فانوس بحرية موزعة على 4 مراحل.',
    primitives: [
      { shape: 'BOX', stage: 1, dx: 0, dy: 0, dz: 0, w: 23, h: 2, l: 23, material: 'POLISHED_DEEPSLATE' },
      { shape: 'BOX', stage: 1, dx: 2, dy: 2, dz: 2, w: 19, h: 1, l: 19, material: 'SMOOTH_QUARTZ' },
      { shape: 'HOLLOW_BOX', stage: 2, dx: 2, dy: 3, dz: 2, w: 19, h: 8, l: 19, material: 'STONE_BRICKS' },
      // 4 Corner Towers
      { shape: 'CYLINDER', stage: 2, dx: 0, dy: 2, dz: 0, w: 5, h: 14, l: 5, material: 'SMOOTH_QUARTZ' },
      { shape: 'CYLINDER', stage: 2, dx: 18, dy: 2, dz: 0, w: 5, h: 14, l: 5, material: 'SMOOTH_QUARTZ' },
      { shape: 'CYLINDER', stage: 2, dx: 0, dy: 2, dz: 18, w: 5, h: 14, l: 5, material: 'SMOOTH_QUARTZ' },
      { shape: 'CYLINDER', stage: 2, dx: 18, dy: 2, dz: 18, w: 5, h: 14, l: 5, material: 'SMOOTH_QUARTZ' },
      // Central Keep & Golden Dome
      { shape: 'HOLLOW_BOX', stage: 2, dx: 6, dy: 3, dz: 6, w: 11, h: 11, l: 11, material: 'SMOOTH_QUARTZ' },
      { shape: 'DOME', stage: 2, dx: 6, dy: 14, dz: 6, w: 11, h: 6, l: 11, material: 'GOLD_BLOCK' },
      // Details: Glass bands & Crowns
      { shape: 'RING', stage: 3, dx: 0, dy: 16, dz: 0, w: 5, h: 1, l: 5, material: 'GOLD_BLOCK' },
      { shape: 'RING', stage: 3, dx: 18, dy: 16, dz: 0, w: 5, h: 1, l: 5, material: 'GOLD_BLOCK' },
      { shape: 'RING', stage: 3, dx: 0, dy: 16, dz: 18, w: 5, h: 1, l: 5, material: 'GOLD_BLOCK' },
      { shape: 'RING', stage: 3, dx: 18, dy: 16, dz: 18, w: 5, h: 1, l: 5, material: 'GOLD_BLOCK' },
      { shape: 'HOLLOW_BOX', stage: 3, dx: 6, dy: 8, dz: 6, w: 11, h: 3, l: 11, material: 'CYAN_STAINED_GLASS' },
      // Lighting
      { shape: 'SPIRE', stage: 4, dx: 10, dy: 20, dz: 10, w: 3, h: 4, l: 3, material: 'SEA_LANTERN' },
      { shape: 'BOX', stage: 4, dx: 2, dy: 17, dz: 2, w: 1, h: 2, l: 1, material: 'SEA_LANTERN' },
      { shape: 'BOX', stage: 4, dx: 20, dy: 17, dz: 2, w: 1, h: 2, l: 1, material: 'SEA_LANTERN' },
      { shape: 'BOX', stage: 4, dx: 2, dy: 17, dz: 20, w: 1, h: 2, l: 1, material: 'SEA_LANTERN' },
      { shape: 'BOX', stage: 4, dx: 20, dy: 17, dz: 20, w: 1, h: 2, l: 1, material: 'SEA_LANTERN' },
    ],
  }),
  compilePrimitivesToBlueprint({
    id: 'preset-skyscraper',
    fileName: 'imperial-diamond-skyscraper.schem',
    titleAr: 'ناطحـة سحـاب كريستالية',
    style: 'skyscraper',
    sourceLabel: 'RONAN Legendary Preset',
    ronanCommands: ['/ronan turbo on', '/ronan build ناطحة سحاب كوارتز 34'],
    aiSummaryAr: 'برج حديث شاهق بهيكل فولاذي أسود وواجهات زجاجية زرقاء وتاج ذهبي مضيء.',
    primitives: [
      { shape: 'BOX', stage: 1, dx: 0, dy: 0, dz: 0, w: 15, h: 2, l: 15, material: 'POLISHED_DEEPSLATE' },
      { shape: 'HOLLOW_BOX', stage: 2, dx: 1, dy: 2, dz: 1, w: 13, h: 24, l: 13, material: 'SMOOTH_QUARTZ' },
      { shape: 'BOX', stage: 2, dx: 5, dy: 2, dz: 5, w: 5, h: 26, l: 5, material: 'POLISHED_BLACKSTONE' },
      { shape: 'HOLLOW_BOX', stage: 3, dx: 1, dy: 4, dz: 1, w: 13, h: 20, l: 13, material: 'LIGHT_BLUE_STAINED_GLASS' },
      { shape: 'HOLLOW_BOX', stage: 2, dx: 3, dy: 26, dz: 3, w: 9, h: 6, l: 9, material: 'GOLD_BLOCK' },
      { shape: 'SPIRE', stage: 4, dx: 6, dy: 32, dz: 6, w: 3, h: 8, l: 3, material: 'SEA_LANTERN' },
    ],
  }),
  compilePrimitivesToBlueprint({
    id: 'preset-mosque',
    fileName: 'grand-imperial-mosque.schem',
    titleAr: 'المسجد الإمبراطوري الكبير',
    style: 'mosque',
    sourceLabel: 'RONAN Legendary Preset',
    ronanCommands: ['/ronan turbo on', '/ronan build مسجد كوارتز 21'],
    aiSummaryAr: 'صحن رخامي واسع وقبة ذهبية مهيبة ومآذن شاهقة بإضاءة ليلية هادئة.',
    primitives: [
      { shape: 'BOX', stage: 1, dx: 0, dy: 0, dz: 0, w: 21, h: 2, l: 21, material: 'SMOOTH_QUARTZ' },
      { shape: 'HOLLOW_BOX', stage: 2, dx: 2, dy: 2, dz: 2, w: 17, h: 7, l: 17, material: 'QUARTZ_BLOCK' },
      { shape: 'DOME', stage: 2, dx: 4, dy: 9, dz: 4, w: 13, h: 7, l: 13, material: 'GOLD_BLOCK' },
      { shape: 'CYLINDER', stage: 2, dx: 0, dy: 2, dz: 0, w: 3, h: 18, l: 3, material: 'QUARTZ_PILLAR' },
      { shape: 'CYLINDER', stage: 2, dx: 18, dy: 2, dz: 0, w: 3, h: 18, l: 3, material: 'QUARTZ_PILLAR' },
      { shape: 'HOLLOW_BOX', stage: 3, dx: 2, dy: 4, dz: 2, w: 17, h: 2, l: 17, material: 'CYAN_STAINED_GLASS' },
      { shape: 'SPIRE', stage: 4, dx: 9, dy: 16, dz: 9, w: 3, h: 3, l: 3, material: 'SEA_LANTERN' },
      { shape: 'BOX', stage: 4, dx: 1, dy: 20, dz: 1, w: 1, h: 2, l: 1, material: 'LANTERN' },
      { shape: 'BOX', stage: 4, dx: 19, dy: 20, dz: 1, w: 1, h: 2, l: 1, material: 'LANTERN' },
    ],
  }),
];
