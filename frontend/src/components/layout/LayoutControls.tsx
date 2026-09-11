import React, { useState } from 'react';
import type { LayoutParams } from '../../api/layouts';
import { Sliders, Zap, RotateCw, Compass, ArrowRightLeft, ShieldAlert, Play, X, ChevronRight } from 'lucide-react';

export interface LayoutControlsProps {
  isOpen: boolean;
  onClose: () => void;
  onGenerate: (params: LayoutParams) => Promise<void>;
  isGenerating: boolean;
  error?: string | null;
}

export const LayoutControls: React.FC<LayoutControlsProps> = ({
  isOpen,
  onClose,
  onGenerate,
  isGenerating,
  error,
}) => {
  // Engineering defaults as specified in requirements
  const [moduleWattage, setModuleWattage] = useState<number>(550);
  const [tiltAngleDeg, setTiltAngleDeg] = useState<number>(15);
  const [azimuthDeg, setAzimuthDeg] = useState<number>(180);
  const [pitchM, setPitchM] = useState<number>(6.0);
  const [tableGapM, setTableGapM] = useState<number>(0.5);
  const [setbackM, setSetbackM] = useState<number>(5.0);
  const [modulesPerRow, setModulesPerRow] = useState<number>(28);
  const [stringsOrRowsHigh, setStringsOrRowsHigh] = useState<number>(2);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onGenerate({
      moduleWattage,
      tiltAngleDeg,
      azimuthDeg,
      pitchM,
      tableGapM,
      setbackM,
      modulesPerRow,
      stringsOrRowsHigh,
      moduleWidthM: 1.134,
      moduleLengthM: 2.278,
    });
  };

  if (!isOpen) return null;

  return (
    <aside className="fixed top-20 right-4 bottom-4 z-[1000] w-80 md:w-96 bg-slate-900/95 backdrop-blur-xl border border-slate-800 rounded-2xl shadow-2xl p-5 flex flex-col gap-4 overflow-y-auto">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-slate-800">
        <div className="flex items-center gap-2 text-white font-bold text-sm">
          <Sliders className="w-4 h-4 text-cyan-400" />
          <span>PV Solar CAD Layout Generator</span>
        </div>
        <button
          onClick={onClose}
          className="p-1 rounded-lg hover:bg-slate-800 text-slate-400 hover:text-white transition-colors cursor-pointer"
          title="Close Sidebar"
        >
          <X className="w-4 h-4" />
        </button>
      </div>

      {/* Error display */}
      {error && (
        <div className="p-3 bg-rose-500/10 border border-rose-500/30 rounded-xl text-rose-300 text-xs flex items-start gap-2">
          <ShieldAlert className="w-4 h-4 text-rose-400 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="flex flex-col gap-4 flex-1">
        {/* Module Wattage (Wp) */}
        <div>
          <label className="text-xs font-semibold text-slate-300 flex items-center justify-between mb-1">
            <span className="flex items-center gap-1.5">
              <Zap className="w-3.5 h-3.5 text-amber-400" />
              Module Wattage (Wp)
            </span>
            <span className="font-mono text-cyan-400">{moduleWattage} Wp</span>
          </label>
          <input
            type="number"
            value={moduleWattage}
            onChange={(e) => setModuleWattage(Number(e.target.value))}
            min={300}
            max={800}
            step={5}
            className="w-full px-3 py-2 bg-slate-950/80 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-white outline-none"
          />
        </div>

        {/* Tilt Angle & Azimuth */}
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="text-xs font-semibold text-slate-300 flex items-center gap-1 mb-1">
              <RotateCw className="w-3.5 h-3.5 text-cyan-400" />
              Tilt Angle (°)
            </label>
            <input
              type="number"
              value={tiltAngleDeg}
              onChange={(e) => setTiltAngleDeg(Number(e.target.value))}
              min={0}
              max={60}
              step={1}
              className="w-full px-3 py-2 bg-slate-950/80 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-white outline-none"
            />
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-300 flex items-center gap-1 mb-1">
              <Compass className="w-3.5 h-3.5 text-cyan-400" />
              Azimuth (°)
            </label>
            <input
              type="number"
              value={azimuthDeg}
              onChange={(e) => setAzimuthDeg(Number(e.target.value))}
              min={0}
              max={360}
              step={1}
              className="w-full px-3 py-2 bg-slate-950/80 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-white outline-none"
            />
          </div>
        </div>

        {/* Row Pitch & Table Gap */}
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="text-xs font-semibold text-slate-300 flex items-center gap-1 mb-1">
              <ArrowRightLeft className="w-3.5 h-3.5 text-cyan-400" />
              Row Pitch (m)
            </label>
            <input
              type="number"
              value={pitchM}
              onChange={(e) => setPitchM(Number(e.target.value))}
              min={1}
              max={20}
              step={0.1}
              className="w-full px-3 py-2 bg-slate-950/80 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-white outline-none"
            />
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-300 flex items-center gap-1 mb-1">
              <ChevronRight className="w-3.5 h-3.5 text-cyan-400" />
              Table Gap (m)
            </label>
            <input
              type="number"
              value={tableGapM}
              onChange={(e) => setTableGapM(Number(e.target.value))}
              min={0}
              max={10}
              step={0.1}
              className="w-full px-3 py-2 bg-slate-950/80 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-white outline-none"
            />
          </div>
        </div>

        {/* Boundary Setback */}
        <div>
          <label className="text-xs font-semibold text-slate-300 flex items-center justify-between mb-1">
            <span>Boundary Setback (m)</span>
            <span className="font-mono text-cyan-400">{setbackM} m</span>
          </label>
          <input
            type="number"
            value={setbackM}
            onChange={(e) => setSetbackM(Number(e.target.value))}
            min={0}
            max={50}
            step={0.5}
            className="w-full px-3 py-2 bg-slate-950/80 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-white outline-none"
          />
        </div>

        {/* Modules per Row / Strings High (Table Config 28x2 2P) */}
        <div className="p-3 bg-slate-950/70 border border-slate-800/80 rounded-xl flex flex-col gap-2">
          <span className="text-[11px] font-semibold text-slate-300 uppercase tracking-wider">
            Table Matrix Config (e.g. 2P / 28 x 2)
          </span>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="text-[10px] text-slate-400 block mb-0.5">Modules / Row</label>
              <input
                type="number"
                value={modulesPerRow}
                onChange={(e) => setModulesPerRow(Number(e.target.value))}
                min={1}
                max={100}
                className="w-full px-2.5 py-1.5 bg-slate-900 border border-slate-800 focus:border-cyan-500 rounded-lg text-xs font-mono text-white outline-none"
              />
            </div>
            <div>
              <label className="text-[10px] text-slate-400 block mb-0.5">Strings High (Rows)</label>
              <input
                type="number"
                value={stringsOrRowsHigh}
                onChange={(e) => setStringsOrRowsHigh(Number(e.target.value))}
                min={1}
                max={10}
                className="w-full px-2.5 py-1.5 bg-slate-900 border border-slate-800 focus:border-cyan-500 rounded-lg text-xs font-mono text-white outline-none"
              />
            </div>
          </div>
          <div className="text-[10px] font-mono text-slate-400 mt-1">
            Total per rack: <span className="text-amber-400 font-bold">{modulesPerRow * stringsOrRowsHigh}</span> modules
          </div>
        </div>

        {/* Submit CTA */}
        <div className="mt-auto pt-2">
          <button
            type="submit"
            disabled={isGenerating}
            className="w-full py-2.5 px-4 bg-gradient-to-r from-cyan-500 to-blue-600 hover:from-cyan-400 hover:to-blue-500 text-slate-950 text-xs font-bold rounded-xl shadow-lg shadow-cyan-500/20 flex items-center justify-center gap-2 transition-all cursor-pointer disabled:opacity-50"
          >
            {isGenerating ? (
              <>
                <div className="w-4 h-4 border-2 border-slate-950/30 border-t-slate-950 rounded-full animate-spin" />
                <span>Computing Spatial PV Layout...</span>
              </>
            ) : (
              <>
                <Play className="w-4 h-4 fill-slate-950" />
                <span>Generate PV Layout</span>
              </>
            )}
          </button>
        </div>
      </form>
    </aside>
  );
};
