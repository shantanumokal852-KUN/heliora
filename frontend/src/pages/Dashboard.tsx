import React from 'react';
import { useAuth } from '../context/AuthContext';
import { Sun, LogOut, Building, User as UserIcon, Shield, Activity, Layers } from 'lucide-react';

export const Dashboard: React.FC = () => {
  const { email, organizationName, role, userId, logout } = useAuth();

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans">
      {/* Top Navigation Bar */}
      <header className="h-16 bg-slate-900/90 border-b border-slate-800 px-6 flex items-center justify-between backdrop-blur-md sticky top-0 z-30">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 bg-gradient-to-tr from-amber-500 to-cyan-400 rounded-lg p-0.5 shadow-md shadow-cyan-500/20 flex items-center justify-center">
            <div className="w-full h-full bg-slate-950 rounded-[6px] flex items-center justify-center">
              <Sun className="w-5 h-5 text-amber-400" />
            </div>
          </div>
          <div>
            <div className="flex items-center gap-2">
              <span className="font-bold tracking-tight text-white">HELIORA</span>
              <span className="text-[10px] px-1.5 py-0.5 rounded bg-cyan-500/10 border border-cyan-500/30 text-cyan-400 font-mono">
                SOLAR CAD
              </span>
            </div>
            <p className="text-[11px] text-slate-400">Multi-Tenant Engineering Platform</p>
          </div>
        </div>

        <div className="flex items-center gap-4">
          <div className="hidden sm:flex items-center gap-3 px-3 py-1.5 bg-slate-950/60 border border-slate-800 rounded-lg text-xs">
            <div className="flex items-center gap-1.5 text-cyan-400 font-medium">
              <Building className="w-3.5 h-3.5" />
              <span>{organizationName || 'Default Org'}</span>
            </div>
            <span className="text-slate-700">|</span>
            <div className="flex items-center gap-1.5 text-slate-300">
              <UserIcon className="w-3.5 h-3.5 text-slate-400" />
              <span>{email}</span>
            </div>
          </div>

          <button
            onClick={logout}
            className="flex items-center gap-2 px-3.5 py-2 bg-rose-500/10 hover:bg-rose-500/20 border border-rose-500/30 text-rose-300 hover:text-rose-200 text-xs font-medium rounded-lg transition-colors cursor-pointer"
          >
            <LogOut className="w-3.5 h-3.5" />
            <span>Log Out</span>
          </button>
        </div>
      </header>

      {/* Main Workspace View */}
      <main className="flex-1 p-6 lg:p-8 max-w-7xl mx-auto w-full flex flex-col gap-6 relative">
        {/* CAD Grid Pattern Overlay */}
        <div 
          className="absolute inset-0 opacity-5 pointer-events-none" 
          style={{
            backgroundImage: `radial-gradient(#38bdf8 1px, transparent 1px), radial-gradient(#38bdf8 1px, #0b0f19 1px)`,
            backgroundSize: '30px 30px',
            backgroundPosition: '0 0, 15px 15px'
          }}
        />

        {/* Welcome Header */}
        <div className="bg-gradient-to-r from-slate-900 via-slate-900/90 to-cyan-950/30 border border-slate-800 rounded-2xl p-6 relative overflow-hidden shadow-xl">
          <div className="absolute right-0 top-0 w-64 h-64 bg-cyan-500/5 rounded-full blur-3xl pointer-events-none" />
          
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <span className="text-xs font-mono text-cyan-400 uppercase tracking-widest">Active Workspace</span>
              <h2 className="text-2xl font-bold text-white mt-1">
                Welcome back, {email?.split('@')[0]}
              </h2>
              <p className="text-slate-400 text-sm mt-1">
                Organization: <strong className="text-slate-200">{organizationName}</strong>
              </p>
            </div>

            <div className="flex items-center gap-3">
              <span className="px-3 py-1.5 bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 text-xs font-mono rounded-lg flex items-center gap-2">
                <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
                DATABASE ONLINE
              </span>
              <span className="px-3 py-1.5 bg-cyan-500/10 border border-cyan-500/30 text-cyan-400 text-xs font-mono rounded-lg flex items-center gap-1.5">
                <Shield className="w-3.5 h-3.5" />
                ROLE: {role || 'ADMIN'}
              </span>
            </div>
          </div>
        </div>

        {/* Metrics Grid */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-5 hover:border-slate-700 transition-colors">
            <div className="flex items-center justify-between text-slate-400 mb-3">
              <span className="text-xs font-mono uppercase tracking-wider">User Identity</span>
              <UserIcon className="w-4 h-4 text-cyan-400" />
            </div>
            <div className="text-sm font-semibold text-white truncate">{email}</div>
            <div className="text-xs text-slate-400 font-mono mt-1 truncate">ID: {userId}</div>
          </div>

          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-5 hover:border-slate-700 transition-colors">
            <div className="flex items-center justify-between text-slate-400 mb-3">
              <span className="text-xs font-mono uppercase tracking-wider">Organization Tenant</span>
              <Building className="w-4 h-4 text-amber-400" />
            </div>
            <div className="text-sm font-semibold text-white">{organizationName}</div>
            <div className="text-xs text-emerald-400 font-mono mt-1">Multi-tenant Data Isolation</div>
          </div>

          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-5 hover:border-slate-700 transition-colors">
            <div className="flex items-center justify-between text-slate-400 mb-3">
              <span className="text-xs font-mono uppercase tracking-wider">Spatial CAD Status</span>
              <Activity className="w-4 h-4 text-emerald-400" />
            </div>
            <div className="text-sm font-semibold text-white">PostGIS Engine Ready</div>
            <div className="text-xs text-slate-400 font-mono mt-1">Leaflet & JTS Spatial Active</div>
          </div>
        </div>

        {/* CAD Canvas Preview Placeholder */}
        <div className="bg-slate-900/40 border border-slate-800 rounded-2xl p-8 text-center flex flex-col items-center justify-center min-h-[280px] border-dashed">
          <div className="w-12 h-12 rounded-xl bg-slate-800/80 border border-slate-700 flex items-center justify-center text-cyan-400 mb-3">
            <Layers className="w-6 h-6" />
          </div>
          <h3 className="text-lg font-semibold text-white">Solar Project Layout & GIS Map Workbench</h3>
          <p className="text-slate-400 text-sm max-w-md mt-1">
            Authentication successfully established. Backend PostGIS database connected for tenant{' '}
            <span className="text-cyan-400">{organizationName}</span>.
          </p>
        </div>
      </main>
    </div>
  );
};
