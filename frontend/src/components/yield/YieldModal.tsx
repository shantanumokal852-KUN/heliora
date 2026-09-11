import React from 'react';
import type { YieldData } from '../../api/yield';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import {
  Zap,
  TrendingUp,
  Activity,
  ShieldAlert,
  X,
  Sun,
  BarChart3,
  Flame,
  CheckCircle2,
} from 'lucide-react';

export interface YieldModalProps {
  isOpen: boolean;
  onClose: () => void;
  data: YieldData | null;
  isLoading: boolean;
  error?: string | null;
}

export const YieldModal: React.FC<YieldModalProps> = ({
  isOpen,
  onClose,
  data,
  isLoading,
  error,
}) => {
  if (!isOpen) return null;

  const chartData = data?.monthlyGenerationMwh
    ? Object.entries(data.monthlyGenerationMwh).map(([month, mwh]) => ({
        month,
        mwh,
      }))
    : [];

  const lossChain = [
    { factor: 'Soiling & Dust Accumulation', loss: '2.0%', eff: '98.0%', impact: 'Low' },
    { factor: 'DC Cabling & Module Mismatch', loss: '3.0%', eff: '97.0%', impact: 'Low-Med' },
    { factor: 'Thermal & Cell Temperature (NOCT)', loss: '6.5%', eff: '93.5%', impact: 'High' },
    { factor: 'Inverter Efficiency Loss', loss: '1.8%', eff: '98.2%', impact: 'Low' },
    { factor: 'AC Cabling & Grid Availability', loss: '1.5%', eff: '98.5%', impact: 'Low' },
  ];

  return (
    <div className="fixed inset-0 z-[2000] bg-slate-950/80 backdrop-blur-md flex items-center justify-center p-4 sm:p-6 overflow-y-auto animate-in fade-in duration-200">
      <div className="bg-slate-900 border border-slate-800 rounded-3xl shadow-2xl w-full max-w-4xl max-h-[90vh] flex flex-col overflow-hidden text-slate-100">
        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-800 flex items-center justify-between bg-slate-900/90 backdrop-blur shrink-0">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 bg-gradient-to-tr from-emerald-500 to-teal-400 rounded-xl p-0.5 shadow-md flex items-center justify-center">
              <div className="w-full h-full bg-slate-950 rounded-[10px] flex items-center justify-center">
                <Zap className="w-5 h-5 text-emerald-400" />
              </div>
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-bold text-white tracking-tight">
                  PV Energy Yield Analytics & Production Model
                </h2>
                <span className="text-[10px] font-mono px-2 py-0.5 rounded bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 font-bold uppercase">
                  P50 Yield Forecast
                </span>
              </div>
              <p className="text-xs text-slate-400">
                12-Month Plane of Array (POA) Irradiance & System Loss Modeling
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-2 rounded-xl hover:bg-slate-800 text-slate-400 hover:text-white transition-colors cursor-pointer"
            title="Close Analytics Window"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-6 overflow-y-auto flex flex-col gap-6">
          {isLoading ? (
            <div className="py-20 flex flex-col items-center justify-center text-slate-400 gap-3">
              <div className="w-8 h-8 border-2 border-emerald-500 border-t-transparent rounded-full animate-spin" />
              <span className="text-sm font-mono tracking-wider">
                Computing Transposition & Production Loss Chain...
              </span>
            </div>
          ) : error ? (
            <div className="p-6 bg-rose-500/10 border border-rose-500/30 rounded-2xl text-rose-300 text-sm flex items-center gap-3">
              <ShieldAlert className="w-6 h-6 text-rose-400 shrink-0" />
              <span>{error}</span>
            </div>
          ) : data ? (
            <>
              {/* Top Metrics Cards */}
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                <div className="p-4 bg-slate-950/80 border border-slate-800 rounded-2xl flex flex-col gap-1">
                  <div className="flex items-center justify-between text-xs text-slate-400 font-medium">
                    <span>Annual Production</span>
                    <Zap className="w-4 h-4 text-emerald-400" />
                  </div>
                  <div className="text-2xl font-bold text-white font-mono mt-1">
                    {data.annualGenerationGwh.toFixed(2)}{' '}
                    <span className="text-xs text-slate-400 font-sans font-normal">GWh/yr</span>
                  </div>
                  <span className="text-[10px] text-emerald-400 font-mono flex items-center gap-1 mt-0.5">
                    <TrendingUp className="w-3 h-3" /> P50 Expected Generation
                  </span>
                </div>

                <div className="p-4 bg-slate-950/80 border border-slate-800 rounded-2xl flex flex-col gap-1">
                  <div className="flex items-center justify-between text-xs text-slate-400 font-medium">
                    <span>Specific Yield</span>
                    <Sun className="w-4 h-4 text-amber-400" />
                  </div>
                  <div className="text-2xl font-bold text-white font-mono mt-1">
                    {data.specificYieldKwhPerKwp.toLocaleString()}{' '}
                    <span className="text-xs text-slate-400 font-sans font-normal">kWh/kWp</span>
                  </div>
                  <span className="text-[10px] text-amber-400 font-mono flex items-center gap-1 mt-0.5">
                    Equivalent Full Load Hours
                  </span>
                </div>

                <div className="p-4 bg-slate-950/80 border border-slate-800 rounded-2xl flex flex-col gap-1">
                  <div className="flex items-center justify-between text-xs text-slate-400 font-medium">
                    <span>Performance Ratio (PR)</span>
                    <Activity className="w-4 h-4 text-cyan-400" />
                  </div>
                  <div className="text-2xl font-bold text-cyan-300 font-mono mt-1">
                    {data.performanceRatioPercent.toFixed(1)}{' '}
                    <span className="text-xs text-slate-400 font-sans font-normal">%</span>
                  </div>
                  <span className="text-[10px] text-cyan-400 font-mono flex items-center gap-1 mt-0.5">
                    <CheckCircle2 className="w-3 h-3" /> Industry Benchmark Standard
                  </span>
                </div>

                <div className="p-4 bg-slate-950/80 border border-slate-800 rounded-2xl flex flex-col gap-1">
                  <div className="flex items-center justify-between text-xs text-slate-400 font-medium">
                    <span>Total System Losses</span>
                    <Flame className="w-4 h-4 text-rose-400" />
                  </div>
                  <div className="text-2xl font-bold text-rose-300 font-mono mt-1">
                    {data.totalLossesPercent.toFixed(1)}{' '}
                    <span className="text-xs text-slate-400 font-sans font-normal">%</span>
                  </div>
                  <span className="text-[10px] text-rose-400 font-mono flex items-center gap-1 mt-0.5">
                    Cumulative Loss Chain
                  </span>
                </div>
              </div>

              {/* 12-Month Generation Recharts Bar Chart */}
              <div className="p-5 bg-slate-950/80 border border-slate-800 rounded-2xl flex flex-col gap-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2 text-sm font-bold text-white">
                    <BarChart3 className="w-4 h-4 text-emerald-400" />
                    <span>Monthly Generation Profile (MWh)</span>
                  </div>
                  <span className="text-[10px] font-mono text-slate-400">
                    Transposed POA Irradiance Model
                  </span>
                </div>

                <div className="h-64 w-full pt-2">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData} margin={{ top: 10, right: 10, left: -10, bottom: 0 }}>
                      <defs>
                        <linearGradient id="emeraldGradient" x1="0" y1="0" x2="0" y2="1">
                          <stop offset="0%" stopColor="#10b981" stopOpacity={0.9} />
                          <stop offset="100%" stopColor="#059669" stopOpacity={0.6} />
                        </linearGradient>
                      </defs>
                      <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" vertical={false} />
                      <XAxis dataKey="month" stroke="#64748b" fontSize={11} tickLine={false} />
                      <YAxis stroke="#64748b" fontSize={11} tickLine={false} />
                      <Tooltip
                        contentStyle={{
                          backgroundColor: '#0f172a',
                          borderColor: '#334155',
                          borderRadius: '0.75rem',
                          color: '#f8fafc',
                          fontSize: '12px',
                          fontFamily: 'monospace',
                        }}
                        formatter={(value: any) => [`${Number(value).toLocaleString()} MWh`, 'Generation']}
                      />
                      <Bar
                        dataKey="mwh"
                        fill="url(#emeraldGradient)"
                        radius={[6, 6, 0, 0]}
                        maxBarSize={40}
                      />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              {/* Loss Chain Breakdown Table */}
              <div className="p-5 bg-slate-950/80 border border-slate-800 rounded-2xl flex flex-col gap-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2 text-sm font-bold text-white">
                    <Flame className="w-4 h-4 text-amber-400" />
                    <span>Production Loss Chain Breakdown</span>
                  </div>
                  <span className="text-[10px] font-mono text-slate-400">
                    IEC 61724 Standard Loss Allocation
                  </span>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs font-mono">
                    <thead>
                      <tr className="border-b border-slate-800 text-slate-400 text-[10px] uppercase">
                        <th className="pb-2 font-semibold">Loss Category / Factor</th>
                        <th className="pb-2 font-semibold">Loss (%)</th>
                        <th className="pb-2 font-semibold">Sub-Efficiency</th>
                        <th className="pb-2 font-semibold text-right">Impact Level</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-800/60 text-slate-300">
                      {lossChain.map((row, idx) => (
                        <tr key={idx} className="hover:bg-slate-900/40 transition-colors">
                          <td className="py-2.5 font-sans font-medium text-white">{row.factor}</td>
                          <td className="py-2.5 text-rose-400 font-bold">{row.loss}</td>
                          <td className="py-2.5 text-emerald-400">{row.eff}</td>
                          <td className="py-2.5 text-right">
                            <span className="px-2 py-0.5 text-[9px] rounded bg-slate-900 border border-slate-800 text-slate-400">
                              {row.impact}
                            </span>
                          </td>
                        </tr>
                      ))}
                      <tr className="bg-slate-900/80 font-bold text-white border-t border-slate-700">
                        <td className="py-2.5 font-sans">Net Performance Ratio (PR)</td>
                        <td className="py-2.5 text-rose-300">{data.totalLossesPercent.toFixed(1)}%</td>
                        <td className="py-2.5 text-cyan-300">{data.performanceRatioPercent.toFixed(1)}%</td>
                        <td className="py-2.5 text-right font-sans text-emerald-400 text-[11px]">
                          System Benchmark PR
                        </td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          ) : (
            <div className="py-12 text-center text-slate-400 text-sm">
              No yield analytics data available for this project.
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
