import JSZip from 'jszip';
import {
  GITHUB_WORKFLOW_YML,
  generateConfigYml,
  type PluginConfigState,
} from '../plugin/ronanBundleMeta';

export interface BundleFileEntry {
  path: string;
  label: string;
  language: 'java' | 'yaml' | 'xml' | 'markdown';
  content: string;
}

const rawPluginFiles = import.meta.glob('/plugin-source/**/*', {
  query: '?raw',
  import: 'default',
  eager: true,
}) as Record<string, string>;

function detectLanguage(filePath: string): BundleFileEntry['language'] {
  if (filePath.endsWith('.java')) return 'java';
  if (filePath.endsWith('.xml')) return 'xml';
  if (filePath.endsWith('.yml') || filePath.endsWith('.yaml')) return 'yaml';
  return 'markdown';
}

export function getRonanV18BundleFiles(config: PluginConfigState): BundleFileEntry[] {
  const entries: BundleFileEntry[] = [];

  for (const [absPath, rawContent] of Object.entries(rawPluginFiles)) {
    const cleanPath = absPath.startsWith('/') ? absPath.slice(1) : absPath;
    if (cleanPath.endsWith('/src/main/resources/config.yml')) continue;
    const parts = cleanPath.split('/');
    entries.push({
      path: cleanPath,
      label: parts[parts.length - 1],
      language: detectLanguage(cleanPath),
      content: rawContent,
    });
  }

  entries.push({
    path: 'plugin-source/src/main/resources/config.yml',
    label: 'config.yml',
    language: 'yaml',
    content: generateConfigYml(config),
  });

  if (!entries.some((e) => e.path === 'plugin-source/.github/workflows/build.yml')) {
    entries.push({
      path: 'plugin-source/.github/workflows/build.yml',
      label: 'build.yml',
      language: 'yaml',
      content: GITHUB_WORKFLOW_YML,
    });
  }

  entries.sort((a, b) => {
    const priority = (p: string) =>
      p.endsWith('pom.xml') ? 0 : p.endsWith('plugin.yml') ? 1 : p.endsWith('config.yml') ? 2 : p.endsWith('.java') ? 3 : 4;
    const pa = priority(a.path);
    const pb = priority(b.path);
    return pa !== pb ? pa - pb : a.path.localeCompare(b.path);
  });

  return entries;
}

export async function buildRonanV18ZipBlob(config: PluginConfigState): Promise<Blob> {
  const zip = new JSZip();
  for (const file of getRonanV18BundleFiles(config)) {
    zip.file(file.path, file.content);
  }
  return zip.generateAsync({ type: 'blob', compression: 'DEFLATE', compressionOptions: { level: 9 } });
}
