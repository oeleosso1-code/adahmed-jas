import { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';
import { ChevronDown, ChevronUp, Pause, Play, RotateCcw, Grid } from 'lucide-react';
import {
  getMaterialVisual,
  STAGES_META,
  type BlueprintModel,
  type BuildStageId,
} from '../shared/blueprintTypes';

interface VoxelStageViewportProps {
  blueprint: BlueprintModel;
}

const _dummy = new THREE.Object3D();
const _color = new THREE.Color();

export function VoxelStageViewport({ blueprint }: VoxelStageViewportProps) {
  const mountRef = useRef<HTMLDivElement | null>(null);
  const [stageFilter, setStageFilter] = useState<'all' | BuildStageId>('all');
  const [isPlaying, setIsPlaying] = useState<boolean>(true);
  const [speedMultiplier, setSpeedMultiplier] = useState<number>(3);
  const [progress, setProgress] = useState<number>(1);
  const [showGrid, setShowGrid] = useState<boolean>(true);
  const [dockCollapsed, setDockCollapsed] = useState<boolean>(false);
  const [contextLost, setContextLost] = useState<boolean>(false);

  const stageFilterRef = useRef(stageFilter);
  const isPlayingRef = useRef(isPlaying);
  const speedRef = useRef(speedMultiplier);
  const progressRef = useRef(progress);
  const showGridRef = useRef(showGrid);
  const resetCamRef = useRef<(() => void) | null>(null);
  const requestRenderRef = useRef<(() => void) | null>(null);

  stageFilterRef.current = stageFilter;
  isPlayingRef.current = isPlaying;
  speedRef.current = speedMultiplier;
  progressRef.current = progress;
  showGridRef.current = showGrid;

  // When blueprint changes, replay construction smoothly from 0%
  useEffect(() => {
    setStageFilter('all');
    setProgress(0.02);
    progressRef.current = 0.02;
    setIsPlaying(true);
    isPlayingRef.current = true;
    resetCamRef.current?.();
  }, [blueprint.id]);

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const isSoftwareGl = (() => {
      try {
        const probe = document.createElement('canvas');
        const gl = probe.getContext('webgl2');
        if (!gl) return true;
        const ext = gl.getExtension('WEBGL_debug_renderer_info');
        const param = ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER;
        const gpu = String(gl.getParameter(param));
        gl.getExtension('WEBGL_lose_context')?.loseContext();
        return /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(gpu);
      } catch {
        return true;
      }
    })();

    const renderer = new THREE.WebGLRenderer({
      antialias: !isSoftwareGl,
      powerPreference: 'high-performance',
    });
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.12;
    renderer.setPixelRatio(isSoftwareGl ? 1 : Math.min(window.devicePixelRatio, 2));
    renderer.shadowMap.enabled = !isSoftwareGl;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.setSize(container.clientWidth, container.clientHeight);
    renderer.domElement.style.width = '100%';
    renderer.domElement.style.height = '100%';
    renderer.domElement.style.display = 'block';
    container.appendChild(renderer.domElement);

    const onContextLost = (e: Event) => {
      e.preventDefault();
      setContextLost(true);
    };
    const onContextRestored = () => {
      setContextLost(false);
    };
    renderer.domElement.addEventListener('webglcontextlost', onContextLost);
    renderer.domElement.addEventListener('webglcontextrestored', onContextRestored);

    const scene = new THREE.Scene();
    scene.background = new THREE.Color('#090E1A');
    scene.fog = new THREE.FogExp2('#090E1A', 0.0085);

    const pmrem = new THREE.PMREMGenerator(renderer);
    scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
    pmrem.dispose();

    const camera = new THREE.PerspectiveCamera(
      46,
      Math.max(1, container.clientWidth) / Math.max(1, container.clientHeight),
      0.2,
      450
    );

    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = !isSoftwareGl;
    controls.dampingFactor = 0.06;
    controls.maxPolarAngle = Math.PI / 2 - 0.04;
    controls.minDistance = 8;
    controls.maxDistance = 160;

    // 3-point warm/cool studio lighting
    const hemi = new THREE.HemisphereLight(0x9ec5ff, 0x1c1917, 0.72);
    scene.add(hemi);

    const keyLight = new THREE.DirectionalLight(0xfff1d6, 1.55);
    keyLight.position.set(28, 46, 26);
    keyLight.castShadow = !isSoftwareGl;
    keyLight.shadow.mapSize.width = 1024;
    keyLight.shadow.mapSize.height = 1024;
    keyLight.shadow.bias = -0.0005;
    keyLight.shadow.normalBias = 0.02;
    scene.add(keyLight);

    const rimLight = new THREE.DirectionalLight(0x60a5fa, 0.55);
    rimLight.position.set(-28, 22, -26);
    scene.add(rimLight);

    // Grounded architectural studio plate & grid
    const floorGeo = new THREE.PlaneGeometry(240, 240);
    const floorMat = new THREE.MeshStandardMaterial({
      color: 0x0d1424,
      roughness: 0.92,
      metalness: 0.08,
    });
    const floor = new THREE.Mesh(floorGeo, floorMat);
    floor.rotation.x = -Math.PI / 2;
    floor.position.y = -0.54;
    floor.receiveShadow = !isSoftwareGl;
    scene.add(floor);

    const grid = new THREE.GridHelper(96, 48, 0x334155, 0x172033);
    grid.position.y = -0.51;
    scene.add(grid);

    // Build InstancedMeshes for opaque and transparent blocks
    const opaqueBlocks = blueprint.blocks.filter((b) => !getMaterialVisual(b.material).transparent);
    const glassBlocks = blueprint.blocks.filter((b) => Boolean(getMaterialVisual(b.material).transparent));

    const boxGeo = new THREE.BoxGeometry(0.96, 0.96, 0.96);

    const opaqueMat = new THREE.MeshStandardMaterial({
      roughness: 0.45,
      metalness: 0.14,
    });
    const glassMat = new THREE.MeshStandardMaterial({
      roughness: 0.15,
      metalness: 0.1,
      transparent: true,
      opacity: 0.56,
      depthWrite: false,
    });

    const halfW = blueprint.width / 2;
    const halfL = blueprint.length / 2;

    const opaqueMesh =
      opaqueBlocks.length > 0 ? new THREE.InstancedMesh(boxGeo, opaqueMat, opaqueBlocks.length) : null;
    if (opaqueMesh) {
      opaqueMesh.castShadow = !isSoftwareGl;
      opaqueMesh.receiveShadow = !isSoftwareGl;
      opaqueMesh.frustumCulled = false;
      for (let i = 0; i < opaqueBlocks.length; i++) {
        const b = opaqueBlocks[i];
        const vis = getMaterialVisual(b.material);
        _dummy.position.set(b.x - halfW + 0.5, b.y, b.z - halfL + 0.5);
        _dummy.scale.set(1, 1, 1);
        _dummy.updateMatrix();
        opaqueMesh.setMatrixAt(i, _dummy.matrix);
        _color.set(vis.color);
        opaqueMesh.setColorAt(i, _color);
      }
      opaqueMesh.instanceMatrix.needsUpdate = true;
      if (opaqueMesh.instanceColor) opaqueMesh.instanceColor.needsUpdate = true;
      opaqueMesh.computeBoundingSphere();
      scene.add(opaqueMesh);
    }

    const glassMesh =
      glassBlocks.length > 0 ? new THREE.InstancedMesh(boxGeo, glassMat, glassBlocks.length) : null;
    if (glassMesh) {
      glassMesh.renderOrder = 2;
      glassMesh.frustumCulled = false;
      for (let i = 0; i < glassBlocks.length; i++) {
        const b = glassBlocks[i];
        const vis = getMaterialVisual(b.material);
        _dummy.position.set(b.x - halfW + 0.5, b.y, b.z - halfL + 0.5);
        _dummy.scale.set(1, 1, 1);
        _dummy.updateMatrix();
        glassMesh.setMatrixAt(i, _dummy.matrix);
        _color.set(vis.color);
        glassMesh.setColorAt(i, _color);
      }
      glassMesh.instanceMatrix.needsUpdate = true;
      if (glassMesh.instanceColor) glassMesh.instanceColor.needsUpdate = true;
      glassMesh.computeBoundingSphere();
      scene.add(glassMesh);
    }

    const fitCamera = () => {
      const span = Math.max(blueprint.width, blueprint.height, blueprint.length, 14);
      camera.position.set(span * 1.15, span * 0.85, span * 1.25);
      controls.target.set(0, Math.max(2, blueprint.height * 0.35), 0);
      controls.update();
    };
    fitCamera();
    resetCamRef.current = () => {
      fitCamera();
      requestRenderRef.current?.();
    };

    if (!isSoftwareGl) {
      renderer.compile(scene, camera);
    }

    const applyVisibility = (ratio: number, stage: 'all' | BuildStageId) => {
      const totalAll = Math.max(1, blueprint.blocks.length);
      const cutoffIndex = Math.floor(ratio * totalAll);
      const cutoffBlock = blueprint.blocks[Math.min(totalAll - 1, Math.max(0, cutoffIndex - 1))];

      if (opaqueMesh) {
        let count = 0;
        for (let i = 0; i < opaqueBlocks.length; i++) {
          const b = opaqueBlocks[i];
          const stageMatch = stage === 'all' ? true : b.stage === stage;
          const withinProgress =
            stage !== 'all'
              ? true
              : ratio >= 0.999 ||
                (cutoffBlock &&
                  (b.stage < cutoffBlock.stage ||
                    (b.stage === cutoffBlock.stage &&
                      (b.y < cutoffBlock.y ||
                        (b.y === cutoffBlock.y && (b.z < cutoffBlock.z || (b.z === cutoffBlock.z && b.x <= cutoffBlock.x)))))));
          if (stageMatch && withinProgress) {
            _dummy.position.set(b.x - halfW + 0.5, b.y, b.z - halfL + 0.5);
            _dummy.scale.set(1, 1, 1);
            _dummy.updateMatrix();
            opaqueMesh.setMatrixAt(count, _dummy.matrix);
            _color.set(getMaterialVisual(b.material).color);
            opaqueMesh.setColorAt(count, _color);
            count++;
          }
        }
        opaqueMesh.count = count;
        opaqueMesh.instanceMatrix.needsUpdate = true;
        if (opaqueMesh.instanceColor) opaqueMesh.instanceColor.needsUpdate = true;
      }

      if (glassMesh) {
        let count = 0;
        for (let i = 0; i < glassBlocks.length; i++) {
          const b = glassBlocks[i];
          const stageMatch = stage === 'all' ? true : b.stage === stage;
          const withinProgress =
            stage !== 'all'
              ? true
              : ratio >= 0.999 ||
                (cutoffBlock &&
                  (b.stage < cutoffBlock.stage ||
                    (b.stage === cutoffBlock.stage && b.y <= cutoffBlock.y)));
          if (stageMatch && withinProgress) {
            _dummy.position.set(b.x - halfW + 0.5, b.y, b.z - halfL + 0.5);
            _dummy.scale.set(1, 1, 1);
            _dummy.updateMatrix();
            glassMesh.setMatrixAt(count, _dummy.matrix);
            _color.set(getMaterialVisual(b.material).color);
            glassMesh.setColorAt(count, _color);
            count++;
          }
        }
        glassMesh.count = count;
        glassMesh.instanceMatrix.needsUpdate = true;
        if (glassMesh.instanceColor) glassMesh.instanceColor.needsUpdate = true;
      }
    };

    let frameId = 0;
    let lastTime = performance.now();
    let renderBusy = false;
    let renderDirty = false;
    let disposed = false;

    const afterDraw = (cb: () => void) => {
      const gl = renderer.getContext() as WebGL2RenderingContext;
      const sync = gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0);
      gl.flush();
      const poll = () => {
        if (disposed) return;
        const state = sync && gl.getSyncParameter(sync, gl.SYNC_STATUS);
        if (state === gl.UNSIGNALED) {
          frameId = window.setTimeout(poll, 5);
        } else {
          if (sync) gl.deleteSync(sync);
          frameId = window.setTimeout(cb, 80);
        }
      };
      frameId = window.setTimeout(poll, 5);
    };

    const requestRender = () => {
      if (disposed) return;
      if (renderBusy) {
        renderDirty = true;
        return;
      }
      renderBusy = true;
      frameId = requestAnimationFrame(() => {
        if (disposed) return;
        renderDirty = false;
        grid.visible = showGridRef.current;
        applyVisibility(progressRef.current, stageFilterRef.current);
        controls.update();
        renderer.render(scene, camera);
        const done = () => {
          renderBusy = false;
          if (renderDirty || isPlayingRef.current) requestRender();
        };
        if (isSoftwareGl) afterDraw(done);
        else done();
      });
    };

    requestRenderRef.current = requestRender;

    const tickPlayback = () => {
      if (disposed) return;
      const now = performance.now();
      const dt = Math.min(0.1, (now - lastTime) / 1000);
      lastTime = now;

      if (isPlayingRef.current && stageFilterRef.current === 'all') {
        const next = Math.min(1, progressRef.current + dt * 0.085 * speedRef.current);
        progressRef.current = next;
        setProgress(next);
        if (next >= 1) {
          isPlayingRef.current = false;
          setIsPlaying(false);
        }
        requestRender();
      }
      if (!disposed) {
        playbackTimer = window.setTimeout(tickPlayback, isSoftwareGl ? 90 : 32);
      }
    };

    let playbackTimer = window.setTimeout(tickPlayback, 32);
    controls.addEventListener('change', requestRender);

    const onResize = () => {
      if (!container || disposed) return;
      const w = Math.max(1, container.clientWidth);
      const h = Math.max(1, container.clientHeight);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
      requestRender();
    };
    window.addEventListener('resize', onResize);

    requestRender();

    return () => {
      disposed = true;
      cancelAnimationFrame(frameId);
      clearTimeout(frameId);
      clearTimeout(playbackTimer);
      window.removeEventListener('resize', onResize);
      controls.removeEventListener('change', requestRender);
      renderer.domElement.removeEventListener('webglcontextlost', onContextLost);
      renderer.domElement.removeEventListener('webglcontextrestored', onContextRestored);
      controls.dispose();
      boxGeo.dispose();
      opaqueMat.dispose();
      glassMat.dispose();
      floorGeo.dispose();
      floorMat.dispose();
      renderer.dispose();
      if (renderer.domElement.parentNode === container) {
        container.removeChild(renderer.domElement);
      }
    };
  }, [blueprint]);

  // Trigger re-render when UI controls mutate without recreating scene
  useEffect(() => {
    requestRenderRef.current?.();
  }, [stageFilter, progress, showGrid]);

  const activeStageNumber: BuildStageId = (() => {
    if (stageFilter !== 'all') return stageFilter;
    const idx = Math.min(blueprint.blocks.length - 1, Math.max(0, Math.floor(progress * blueprint.blocks.length) - 1));
    return blueprint.blocks[idx]?.stage ?? 1;
  })();

  const activeStageMeta = STAGES_META.find((s) => s.id === activeStageNumber) ?? STAGES_META[0];

  return (
    <div className="relative w-full h-[540px] lg:h-[620px] rounded-xl overflow-hidden border border-slate-800 bg-[#090E1A]">
      {/* Dedicated empty Three.js WebGL mount container */}
      <div ref={mountRef} className="w-full h-full" />

      {contextLost && (
        <div className="absolute inset-0 flex items-center justify-center bg-[#090E1A] text-slate-300 text-sm">
          تم فقدان سياق WebGL مؤقتاً — أعد تحميل المشهد
        </div>
      )}

      {/* Top minimal overlay spec bar (solid dark backing, no backdrop-blur over WebGL) */}
      <div className="absolute top-4 right-4 left-4 flex flex-wrap items-center justify-between gap-3 pointer-events-none">
        <div className="pointer-events-auto bg-[#0B111E]/90 border border-slate-800 rounded-lg px-4 py-2.5 flex items-center gap-4">
          <div>
            <div className="text-sm font-semibold text-slate-100">{blueprint.titleAr}</div>
            <div className="text-xs text-slate-400 flex items-center gap-2">
              <span className="font-mono">{blueprint.width}×{blueprint.height}×{blueprint.length}</span>
              <span aria-hidden="true">·</span>
              <span className="font-mono">{blueprint.blocks.length.toLocaleString()} بلوك</span>
              <span aria-hidden="true">·</span>
              <span>المرحلة {activeStageMeta.id}/4: {activeStageMeta.titleAr}</span>
            </div>
          </div>
        </div>

        <div className="pointer-events-auto flex items-center gap-2">
          <button
            type="button"
            onClick={() => setShowGrid((v) => !v)}
            className={`px-3 py-2 rounded-lg border text-xs font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 ${
              showGrid
                ? 'bg-slate-800 border-slate-700 text-slate-100'
                : 'bg-[#0B111E]/90 border-slate-800 text-slate-400 hover:text-slate-200'
            }`}
          >
            <Grid className="w-3.5 h-3.5" />
            <span>الشبكة</span>
          </button>
          <button
            type="button"
            onClick={() => resetCamRef.current?.()}
            className="px-3 py-2 rounded-lg bg-[#0B111E]/90 border border-slate-800 text-slate-300 hover:text-white text-xs font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>إعادة الكاميرا</span>
          </button>
        </div>
      </div>

      {/* Collapsible Unified Bottom Control Dock */}
      <div className="absolute bottom-4 left-1/2 -translate-x-1/2 w-[min(920px,94%)] flex flex-col items-center pointer-events-none">
        <button
          type="button"
          onClick={() => setDockCollapsed((c) => !c)}
          className="pointer-events-auto mb-1.5 px-3 py-1 rounded-md bg-[#0B111E]/95 border border-slate-800 text-[11px] font-medium text-slate-300 hover:text-white flex items-center gap-1 whitespace-nowrap"
        >
          {dockCollapsed ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
          <span>{dockCollapsed ? 'إظهار أدوات المراحل' : 'إخفاء الأدوات'}</span>
        </button>

        {!dockCollapsed && (
          <div className="pointer-events-auto w-full bg-[#0D1526]/95 border border-slate-800 rounded-xl p-3 flex flex-col gap-3 shadow-xl">
            {/* Stage Selector Tabs */}
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap items-center gap-1 p-1 bg-[#090E1A] rounded-lg border border-slate-800">
                <button
                  type="button"
                  onClick={() => {
                    setStageFilter('all');
                    setProgress(1);
                    setIsPlaying(false);
                  }}
                  className={`px-3 py-1.5 rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                    stageFilter === 'all' ? 'bg-amber-500 text-slate-950 font-semibold' : 'text-slate-400 hover:text-slate-100'
                  }`}
                >
                  كامل البناء
                </button>
                {STAGES_META.map((stage) => (
                  <button
                    key={stage.id}
                    type="button"
                    onClick={() => {
                      setIsPlaying(false);
                      setStageFilter(stage.id);
                    }}
                    className={`px-3 py-1.5 rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                      stageFilter === stage.id
                        ? 'bg-slate-800 text-white border border-slate-600'
                        : 'text-slate-400 hover:text-slate-100'
                    }`}
                  >
                    {stage.id}. {stage.titleAr}
                  </button>
                ))}
              </div>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setStageFilter('all');
                    if (progress >= 0.99 && !isPlaying) {
                      setProgress(0.02);
                      progressRef.current = 0.02;
                    }
                    setIsPlaying((p) => !p);
                  }}
                  className="px-3.5 py-1.5 rounded-lg bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-semibold flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                >
                  {isPlaying ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
                  <span>{isPlaying ? 'إيقاف' : 'تشغيل المراحل'}</span>
                </button>

                <div className="flex items-center gap-1 bg-[#090E1A] border border-slate-800 rounded-lg p-1">
                  {[1, 3, 8].map((spd) => (
                    <button
                      key={spd}
                      type="button"
                      onClick={() => setSpeedMultiplier(spd)}
                      className={`px-2 py-1 rounded text-[11px] font-mono transition-colors ${
                        speedMultiplier === spd ? 'bg-slate-700 text-white' : 'text-slate-400 hover:text-slate-200'
                      }`}
                    >
                      {spd}x
                    </button>
                  ))}
                </div>
              </div>
            </div>

            {/* Scrubber Bar */}
            <div className="flex items-center gap-3">
              <span className="text-[11px] font-mono text-slate-400 w-12 text-left">
                {Math.round((stageFilter === 'all' ? progress : 1) * 100)}%
              </span>
              <input
                type="range"
                min={0.01}
                max={1}
                step={0.01}
                value={stageFilter === 'all' ? progress : 1}
                onChange={(e) => {
                  setStageFilter('all');
                  setIsPlaying(false);
                  const val = Number(e.target.value);
                  progressRef.current = val;
                  setProgress(val);
                }}
                aria-label="نسبة تقدم مراحل البناء"
                className="w-full accent-amber-500 cursor-pointer h-1.5 bg-slate-800 rounded-lg"
              />
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
