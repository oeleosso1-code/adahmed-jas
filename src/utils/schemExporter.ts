import { gzip } from 'pako';
import type { BlueprintModel } from '../shared/blueprintTypes';

class NbtWriter {
  private buf: number[] = [];

  writeByte(v: number) {
    this.buf.push(v & 0xff);
  }

  writeShort(v: number) {
    this.buf.push((v >> 8) & 0xff, v & 0xff);
  }

  writeInt(v: number) {
    this.buf.push((v >> 24) & 0xff, (v >> 16) & 0xff, (v >> 8) & 0xff, v & 0xff);
  }

  writeStringPayload(str: string) {
    const bytes = new TextEncoder().encode(str);
    this.writeShort(bytes.length);
    for (let i = 0; i < bytes.length; i++) {
      this.buf.push(bytes[i]);
    }
  }

  writeTagHeader(type: number, name: string) {
    this.writeByte(type);
    this.writeStringPayload(name);
  }

  writeIntTag(name: string, value: number) {
    this.writeTagHeader(3, name);
    this.writeInt(value);
  }

  writeShortTag(name: string, value: number) {
    this.writeTagHeader(2, name);
    this.writeShort(value);
  }

  writeByteArrayTag(name: string, data: Uint8Array) {
    this.writeTagHeader(7, name);
    this.writeInt(data.length);
    for (let i = 0; i < data.length; i++) {
      this.buf.push(data[i]);
    }
  }

  toUint8Array(): Uint8Array {
    return new Uint8Array(this.buf);
  }
}

/**
 * Encodes a BlueprintModel into a real gzipped Sponge Schematic v2 (.schem)
 * compatible with RONAN ArchitectEngine and WorldEdit/FAWE.
 */
export function exportBlueprintToSpongeSchem(bp: BlueprintModel): Blob {
  const w = Math.max(1, bp.width);
  const h = Math.max(1, bp.height);
  const l = Math.max(1, bp.length);

  const paletteMap = new Map<string, number>();
  paletteMap.set('minecraft:air', 0);

  for (const block of bp.blocks) {
    const state = `minecraft:${block.material.toLowerCase()}`;
    if (!paletteMap.has(state)) {
      paletteMap.set(state, paletteMap.size);
    }
  }

  const totalCells = w * h * l;
  const grid = new Int32Array(totalCells);
  const layerSize = w * l;

  for (const block of bp.blocks) {
    if (block.x < 0 || block.x >= w || block.y < 0 || block.y >= h || block.z < 0 || block.z >= l) continue;
    const state = `minecraft:${block.material.toLowerCase()}`;
    const idx = paletteMap.get(state) ?? 0;
    grid[block.y * layerSize + block.z * w + block.x] = idx;
  }

  // VarInt encode BlockData
  const varInts: number[] = [];
  for (let i = 0; i < grid.length; i++) {
    let val = grid[i];
    while ((val & ~0x7f) !== 0) {
      varInts.push((val & 0x7f) | 0x80);
      val >>>= 7;
    }
    varInts.push(val & 0x7f);
  }

  const nbt = new NbtWriter();
  // Root compound: "Schematic"
  nbt.writeTagHeader(10, 'Schematic');
  nbt.writeIntTag('Version', 2);
  nbt.writeIntTag('DataVersion', 3955);
  nbt.writeShortTag('Width', w);
  nbt.writeShortTag('Height', h);
  nbt.writeShortTag('Length', l);
  nbt.writeIntTag('PaletteMax', paletteMap.size);

  // Palette compound
  nbt.writeTagHeader(10, 'Palette');
  for (const [state, id] of paletteMap.entries()) {
    nbt.writeIntTag(state, id);
  }
  nbt.writeByte(0); // End Palette

  nbt.writeByteArrayTag('BlockData', new Uint8Array(varInts));
  nbt.writeByte(0); // End Schematic

  const gzipped = gzip(nbt.toUint8Array());
  return new Blob([new Uint8Array(gzipped)], { type: 'application/octet-stream' });
}

export function triggerBlobDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 2000);
}
