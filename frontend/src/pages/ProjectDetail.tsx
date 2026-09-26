import React, { useEffect, useState, useMemo } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { MapContainer, TileLayer, GeoJSON, useMap } from 'react-leaflet';
import L from 'leaflet';
import { getProjectById, uploadBoundary, type Project } from '../api/projects';
import { getActiveLayout, generateLayout, exportLayoutDxf, type LayoutResponse, type LayoutParams } from '../api/layouts';
import { getExclusions, createExclusion, deleteExclusion, type ExclusionZone } from '../api/exclusions';
import { getYield, type YieldData } from '../api/yield';
import { LayoutControls } from '../components/layout/LayoutControls';
import { YieldModal } from '../components/yield/YieldModal';
import {
  ArrowLeft,
  Sun,
  Layers,
  Zap,
  MapPin,
  Upload,
  FileCode,
  CheckCircle2,
  AlertCircle,
  Eye,
  EyeOff,
  Sliders,
  Grid,
  TrendingUp,
  Ban,
  Trash2,
  Plus,
  RefreshCw,
  X,
  BarChart2,
  Download,
} from 'lucide-react';

// Sub-component to dynamically adjust map bounds when boundary, layout, or exclusion GeoJSON updates
const MapBoundsAdjuster: React.FC<{
  boundaryGeoJson?: any;
  layoutGeoJson?: any;
  exclusionGeoJsons?: any[];
}> = ({ boundaryGeoJson, layoutGeoJson, exclusionGeoJsons }) => {
  const map = useMap();

  useEffect(() => {
    try {
      const group = L.featureGroup();
      let hasData = false;
      if (boundaryGeoJson) {
        group.addLayer(L.geoJSON(boundaryGeoJson));
        hasData = true;
      }
      if (layoutGeoJson) {
        group.addLayer(L.geoJSON(layoutGeoJson));
        hasData = true;
      }
      if (exclusionGeoJsons && exclusionGeoJsons.length > 0) {
        exclusionGeoJsons.forEach((geo) => {
          if (geo) {
            group.addLayer(L.geoJSON(geo));
            hasData = true;
          }
        });
      }
      if (hasData) {
        const bounds = group.getBounds();
        if (bounds.isValid()) {
          map.fitBounds(bounds, { padding: [50, 50] });
        }
      }
    } catch (err) {
      console.error('Error fitting bounds:', err);
    }
  }, [boundaryGeoJson, layoutGeoJson, exclusionGeoJsons, map]);

  return null;
};

const SAMPLE_BOUNDARY_GEOJSON = JSON.stringify(
  {
    type: 'Polygon',
    coordinates: [
      [
        [73.0, 18.7],
        [73.004, 18.7],
        [73.004, 18.704],
        [73.0, 18.704],
        [73.0, 18.7],
      ],
    ],
  },
  null,
  2
);

const SAMPLE_EXCLUSION_GEOJSON = JSON.stringify(
  {
    type: 'Polygon',
    coordinates: [
      [
        [73.001, 18.701],
        [73.002, 18.701],
        [73.002, 18.702],
        [73.001, 18.702],
        [73.001, 18.701],
      ],
    ],
  },
  null,
  2
);

export const ProjectDetail: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const [project, setProject] = useState<Project | null>(null);
  const [activeLayout, setActiveLayout] = useState<LayoutResponse | null>(null);
  const [exclusions, setExclusions] = useState<ExclusionZone[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  // Boundary Upload State & Sidebar Panels State
  const [geoJsonInput, setGeoJsonInput] = useState<string>('');
  const [isUploading, setIsUploading] = useState<boolean>(false);
  const [uploadMessage, setUploadMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Panel visibility booleans
  const [showBoundaryModal, setShowBoundaryModal] = useState<boolean>(false);
  const [showExclusionModal, setShowExclusionModal] = useState<boolean>(false);
  const [showCadPanel, setShowCadPanel] = useState<boolean>(true);
  const [showYieldModal, setShowYieldModal] = useState<boolean>(false);

  // Yield Data state
  const [yieldData, setYieldData] = useState<YieldData | null>(null);
  const [isFetchingYield, setIsFetchingYield] = useState<boolean>(false);
  const [yieldError, setYieldError] = useState<string | null>(null);

  // Layer Toggles
  const [showBoundary, setShowBoundary] = useState<boolean>(true);
  const [showTables, setShowTables] = useState<boolean>(true);
  const [showExclusions, setShowExclusions] = useState<boolean>(true);

  // Layout Generator state
  const [isGeneratingLayout, setIsGeneratingLayout] = useState<boolean>(false);
  const [layoutError, setLayoutError] = useState<string | null>(null);

  // DXF Export state
  const [isExportingDxf, setIsExportingDxf] = useState<boolean>(false);

  // Exclusion Form State
  const [exclusionName, setExclusionName] = useState<string>('Water Body Buffer');
  const [exclusionType, setExclusionType] = useState<string>('Water');
  const [exclusionSetbackM, setExclusionSetbackM] = useState<number>(10);
  const [exclusionGeoJsonInput, setExclusionGeoJsonInput] = useState<string>('');
  const [isCreatingExclusion, setIsCreatingExclusion] = useState<boolean>(false);
  const [exclusionMessage, setExclusionMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [showRegeneratePrompt, setShowRegeneratePrompt] = useState<boolean>(false);

  const fetchProjectData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      setError(null);
      const data = await getProjectById(id);
      setProject(data);
      if (data.boundaryGeoJson) {
        try {
          const parsed = JSON.parse(data.boundaryGeoJson);
          setGeoJsonInput(JSON.stringify(parsed, null, 2));
        } catch {
          setGeoJsonInput(data.boundaryGeoJson);
        }
      }

      // Fetch active layout if exists
      try {
        const layoutData = await getActiveLayout(id);
        setActiveLayout(layoutData);
      } catch {
        // Active layout may not exist yet
      }

      // Fetch exclusions list
      try {
        const exclusionsData = await getExclusions(id);
        setExclusions(exclusionsData || []);
      } catch {
        // Exclusions may not exist yet
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to load solar project details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProjectData();
  }, [id]);

  useEffect(() => {
    setYieldData(null);
  }, [activeLayout?.id]);

  const parsedBoundaryGeoJson = useMemo(() => {
    if (!project?.boundaryGeoJson) return null;
    try {
      return JSON.parse(project.boundaryGeoJson);
    } catch {
      return null;
    }
  }, [project?.boundaryGeoJson]);

  const parsedLayoutGeoJson = useMemo(() => {
    const rawGeoJson = activeLayout?.tablesGeoJson || activeLayout?.layoutGeoJson;
    if (!rawGeoJson) return null;
    if (typeof rawGeoJson === 'object') return rawGeoJson;
    try {
      return JSON.parse(rawGeoJson);
    } catch {
      return null;
    }
  }, [activeLayout?.tablesGeoJson, activeLayout?.layoutGeoJson]);

  const parsedExclusionGeoJsons = useMemo(() => {
    return exclusions.map((zone) => {
      if (!zone.geoJson) return null;
      if (typeof zone.geoJson === 'object') return zone.geoJson;
      try {
        return JSON.parse(zone.geoJson);
      } catch {
        return null;
      }
    }).filter(Boolean);
  }, [exclusions]);

  const handleUploadBoundary = async () => {
    if (!id || !geoJsonInput.trim()) return;
    setIsUploading(true);
    setUploadMessage(null);

    try {
      const updatedProject = await uploadBoundary(id, geoJsonInput.trim());
      setProject(updatedProject);
      setUploadMessage({ type: 'success', text: 'Spatial boundary successfully ingested into PostGIS!' });
    } catch (err: any) {
      const msg = err.response?.data?.message || err.response?.data?.error || 'Invalid GeoJSON boundary format.';
      setUploadMessage({ type: 'error', text: msg });
    } finally {
      setIsUploading(false);
    }
  };

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      const text = event.target?.result as string;
      if (text) {
        setGeoJsonInput(text);
      }
    };
    reader.readAsText(file);
  };

  const handleExclusionFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      const text = event.target?.result as string;
      if (text) {
        setExclusionGeoJsonInput(text);
      }
    };
    reader.readAsText(file);
  };

  const handleGenerateLayout = async (params?: LayoutParams) => {
    if (!id) return;
    setIsGeneratingLayout(true);
    setLayoutError(null);

    const defaultParams: LayoutParams = {
      moduleWattage: 550,
      tiltAngleDeg: 15,
      azimuthDeg: 180,
      pitchM: 6.0,
      tableGapM: 0.5,
      setbackM: 5.0,
      modulesPerRow: 28,
      stringsOrRowsHigh: 2,
    };

    try {
      const layout = await generateLayout(id, params || defaultParams);
      setActiveLayout(layout);
      setShowTables(true);
      setShowRegeneratePrompt(false);
    } catch (err: any) {
      const msg = err.response?.data?.message || err.response?.data?.error || 'Failed to generate solar CAD layout.';
      setLayoutError(msg);
    } finally {
      setIsGeneratingLayout(false);
    }
  };

  const handleOpenYieldModal = async () => {
    if (!id || !activeLayout) return;
    setShowYieldModal(true);
    if (!yieldData) {
      setIsFetchingYield(true);
      setYieldError(null);
      try {
        const data = await getYield(id);
        setYieldData(data);
      } catch (err: any) {
        const msg = err.response?.data?.message || err.response?.data?.error || 'Failed to compute yield analytics.';
        setYieldError(msg);
      } finally {
        setIsFetchingYield(false);
      }
    }
  };

  const handleExportDxf = async () => {
    if (!id || !project || !activeLayout) return;
    setIsExportingDxf(true);
    try {
      const filename = project.name ? project.name.replace(/[^a-zA-Z0-9_-]/g, '_') : 'project';
      await exportLayoutDxf(id, filename);
    } catch (err: any) {
      console.error('DXF export error:', err);
      alert(err?.response?.data?.message || 'Failed to export DXF CAD file.');
    } finally {
      setIsExportingDxf(false);
    }
  };

  const handleAddExclusion = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!id || !exclusionGeoJsonInput.trim()) return;
    setIsCreatingExclusion(true);
    setExclusionMessage(null);

    try {
      const newExclusion = await createExclusion(id, {
        name: exclusionName || 'Exclusion Zone',
        type: exclusionType,
        setbackM: exclusionSetbackM,
        geoJson: exclusionGeoJsonInput.trim(),
      });
      setExclusions((prev) => [...prev, newExclusion]);
      setExclusionMessage({ type: 'success', text: 'Exclusion zone successfully added!' });
      setExclusionGeoJsonInput('');
      setShowRegeneratePrompt(true);
    } catch (err: any) {
      const msg = err.response?.data?.message || err.response?.data?.error || 'Failed to ingest exclusion zone.';
      setExclusionMessage({ type: 'error', text: msg });
    } finally {
      setIsCreatingExclusion(false);
    }
  };

  const handleDeleteExclusion = async (exclusionId: string) => {
    if (!id) return;
    try {
      await deleteExclusion(id, exclusionId);
      setExclusions((prev) => prev.filter((z) => z.id !== exclusionId));
      setShowRegeneratePrompt(true);
    } catch (err: any) {
      console.error('Failed to delete exclusion:', err);
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-slate-950 flex items-center justify-center text-slate-400">
        <div className="flex flex-col items-center gap-3">
          <div className="w-8 h-8 border-2 border-cyan-500 border-t-transparent rounded-full animate-spin" />
          <span className="text-sm font-mono tracking-wider">Loading GIS Map Workbench...</span>
        </div>
      </div>
    );
  }

  if (error || !project) {
    return (
      <div className="min-h-screen bg-slate-950 p-8 flex items-center justify-center">
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-8 max-w-md w-full text-center">
          <AlertCircle className="w-10 h-10 text-rose-400 mx-auto mb-4" />
          <h2 className="text-lg font-bold text-white mb-2">Project Access Error</h2>
          <p className="text-sm text-slate-400 mb-6">{error || 'Project not found'}</p>
          <Link
            to="/projects"
            className="px-4 py-2 bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-semibold rounded-lg transition-colors inline-flex items-center gap-2"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Return to Projects</span>
          </Link>
        </div>
      </div>
    );
  }

  const hasArea = project.usableAreaSqm && project.usableAreaSqm > 0;
  const areaHectares = hasArea ? (project.usableAreaSqm! / 10000).toFixed(2) : null;
  const areaSqmFormatted = hasArea ? project.usableAreaSqm!.toLocaleString(undefined, { maximumFractionDigits: 0 }) : null;

  const targetCapacityMw = project.targetCapacityMw || 0;
  const installedMwp = activeLayout ? activeLayout.totalCapacityMwp : 0;
  const capacityPctOfTarget = targetCapacityMw > 0 && installedMwp > 0
    ? ((installedMwp / targetCapacityMw) * 100).toFixed(1)
    : null;

  const gcrDisplay = activeLayout
    ? (activeLayout.groundCoverageRatio > 1
        ? activeLayout.groundCoverageRatio
        : activeLayout.groundCoverageRatio * 100).toFixed(1)
    : null;

  const hasBoundary = Boolean(project.boundaryGeoJson);

  return (
    <div className="h-screen w-screen bg-slate-950 text-slate-100 flex flex-col overflow-hidden font-sans">
      {/* Top Navigation Bar */}
      <header className="h-16 bg-slate-900/95 border-b border-slate-800 px-6 flex items-center justify-between backdrop-blur-md z-[1000] relative shrink-0">
        <div className="flex items-center gap-4">
          <button
            onClick={() => navigate('/projects')}
            className="p-2 bg-slate-800/80 hover:bg-slate-800 text-slate-300 hover:text-white rounded-lg border border-slate-700 transition-colors flex items-center gap-2 text-xs font-medium cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" />
            <span className="hidden sm:inline">Projects</span>
          </button>

          <div className="h-6 w-[1px] bg-slate-800" />

          <div className="flex items-center gap-3">
            <div className="w-8 h-8 bg-gradient-to-tr from-amber-500 to-cyan-400 rounded-lg p-0.5 shadow-md flex items-center justify-center">
              <div className="w-full h-full bg-slate-950 rounded-[6px] flex items-center justify-center">
                <Sun className="w-4 h-4 text-amber-400" />
              </div>
            </div>

            <div>
              <div className="flex items-center gap-2">
                <h1 className="font-bold text-base text-white tracking-tight">{project.name}</h1>
                <span className="text-[10px] font-mono px-2 py-0.5 rounded bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 uppercase">
                  {project.status}
                </span>
              </div>
              <p className="text-[11px] text-slate-400 flex items-center gap-1">
                <MapPin className="w-3 h-3 text-slate-500" />
                <span>{project.location || 'Unspecified Location'}</span>
              </p>
            </div>
          </div>
        </div>

        {/* Layout Summary KPI Banner & Toolbar */}
        <div className="flex items-center gap-3">
          {/* Active Layout Summary KPI Banner */}
          {activeLayout ? (
            <div className="hidden lg:flex items-center gap-4 px-4 py-1.5 bg-slate-950/90 border border-cyan-500/30 rounded-xl text-xs font-mono">
              <div className="flex items-center gap-1.5 text-amber-400">
                <Zap className="w-3.5 h-3.5 shrink-0" />
                <span className="text-slate-400 text-[10px]">Installed:</span>
                <span className="font-bold text-white text-sm">{activeLayout.totalCapacityMwp.toFixed(2)} MWp</span>
                {capacityPctOfTarget && (
                  <span className="text-[10px] px-1.5 py-0.5 rounded bg-amber-500/10 text-amber-300 border border-amber-500/30">
                    {capacityPctOfTarget}% target
                  </span>
                )}
              </div>

              <span className="text-slate-800">|</span>

              <div className="flex items-center gap-1 text-cyan-300">
                <Grid className="w-3.5 h-3.5 text-cyan-400" />
                <span className="font-bold text-white">{activeLayout.totalModules.toLocaleString()}</span>
                <span className="text-slate-400 text-[10px]">modules</span>
              </div>

              <span className="text-slate-800">|</span>

              <div className="flex items-center gap-1 text-slate-300">
                <span className="font-bold text-white">{activeLayout.totalTables.toLocaleString()}</span>
                <span className="text-slate-400 text-[10px]">racks</span>
              </div>

              <span className="text-slate-800">|</span>

              <div className="flex items-center gap-1 text-emerald-400">
                <TrendingUp className="w-3.5 h-3.5" />
                <span className="text-slate-400 text-[10px]">GCR:</span>
                <span className="font-bold text-emerald-300">{gcrDisplay}%</span>
              </div>
            </div>
          ) : (
            <div className="px-3.5 py-1.5 bg-slate-950/80 border border-slate-800 rounded-xl flex items-center gap-4 text-xs font-mono">
              <div className="flex items-center gap-1.5 text-amber-400">
                <Zap className="w-3.5 h-3.5 shrink-0" />
                <span className="text-slate-400 text-[10px]">Target:</span>
                <span className="font-bold text-white">{project.targetCapacityMw || 0}</span>
                <span className="text-slate-400 text-[10px]">MWp</span>
              </div>

              <span className="text-slate-700">|</span>

              <div className="flex items-center gap-1.5 text-cyan-400">
                <Layers className="w-3.5 h-3.5 shrink-0" />
                {hasArea ? (
                  <span>
                    <strong className="text-white">{areaHectares}</strong> ha{' '}
                    <span className="text-slate-400 text-[10px]">({areaSqmFormatted} m²)</span>
                  </span>
                ) : (
                  <span className="text-amber-400/80 font-sans text-[11px]">No Boundary Ingested</span>
                )}
              </div>
            </div>
          )}

          {/* Panel Toggle CTAs */}
          <div className="flex items-center gap-2">
            <button
              onClick={() => setShowBoundaryModal((prev) => !prev)}
              className={`p-2 rounded-lg border text-xs font-medium transition-colors cursor-pointer flex items-center gap-1.5 ${
                showBoundaryModal
                  ? 'bg-amber-500/10 border-amber-500/40 text-amber-300'
                  : 'bg-slate-800/80 border-slate-700 text-slate-300 hover:text-white'
              }`}
              title="Boundary Ingestion Panel"
            >
              <FileCode className="w-4 h-4" />
              <span className="hidden md:inline">Boundary GIS</span>
            </button>

            <button
              onClick={() => setShowExclusionModal((prev) => !prev)}
              className={`p-2 rounded-lg border text-xs font-medium transition-colors cursor-pointer flex items-center gap-1.5 ${
                showExclusionModal
                  ? 'bg-rose-500/10 border-rose-500/40 text-rose-300'
                  : 'bg-slate-800/80 border-slate-700 text-slate-300 hover:text-white'
              }`}
              title="Exclusion Zones Manager"
            >
              <Ban className="w-4 h-4 text-rose-400" />
              <span className="hidden md:inline">Exclusions</span>
              {exclusions.length > 0 && (
                <span className="px-1.5 py-0.2 rounded-full bg-rose-500 text-slate-950 font-bold text-[10px]">
                  {exclusions.length}
                </span>
              )}
            </button>

            <button
              onClick={() => setShowCadPanel((prev) => !prev)}
              className={`p-2 rounded-lg border text-xs font-medium transition-colors cursor-pointer flex items-center gap-1.5 ${
                showCadPanel
                  ? 'bg-cyan-500/10 border-cyan-500/40 text-cyan-300'
                  : 'bg-slate-800/80 border-slate-700 text-slate-300 hover:text-white'
              }`}
              title="CAD PV Layout Sidebar"
            >
              <Sliders className="w-4 h-4" />
              <span className="hidden md:inline">CAD Controls</span>
            </button>

            {/* Yield Analytics Button */}
            <button
              onClick={handleOpenYieldModal}
              disabled={!activeLayout}
              className={`p-2 rounded-lg border text-xs font-medium transition-colors flex items-center gap-1.5 ${
                !activeLayout
                  ? 'bg-slate-800/40 border-slate-800 text-slate-500 cursor-not-allowed opacity-50'
                  : showYieldModal
                  ? 'bg-emerald-500/20 border-emerald-500/40 text-emerald-300 cursor-pointer'
                  : 'bg-gradient-to-r from-emerald-500/20 to-teal-500/20 hover:from-emerald-500/30 hover:to-teal-500/30 border-emerald-500/40 text-emerald-300 cursor-pointer shadow-md shadow-emerald-500/10'
              }`}
              title={activeLayout ? 'PV Energy Yield Analytics' : 'Generate a layout first to view yield analytics'}
            >
              <BarChart2 className="w-4 h-4 text-emerald-400" />
              <span className="hidden md:inline font-bold">Yield Analytics</span>
            </button>

            {/* Export DXF Button */}
            <button
              onClick={handleExportDxf}
              disabled={!activeLayout || isExportingDxf}
              className={`p-2 rounded-lg border text-xs font-medium transition-colors flex items-center gap-1.5 ${
                !activeLayout
                  ? 'bg-slate-800/40 border-slate-800 text-slate-500 cursor-not-allowed opacity-50'
                  : 'bg-gradient-to-r from-cyan-600/20 to-blue-600/20 hover:from-cyan-600/30 hover:to-blue-600/30 border-cyan-500/40 text-cyan-300 cursor-pointer shadow-md shadow-cyan-500/10'
              }`}
              title={activeLayout ? 'Export AutoCAD DXF CAD drawing file' : 'Generate layout first'}
            >
              {isExportingDxf ? (
                <div className="w-4 h-4 border-2 border-cyan-400/30 border-t-cyan-400 rounded-full animate-spin" />
              ) : (
                <Download className="w-4 h-4 text-cyan-400" />
              )}
              <span className="hidden md:inline font-bold">Export DXF</span>
            </button>
          </div>
        </div>
      </header>

      {/* Main Workspace Area (Map + Panels + Map Layer Controls) */}
      <div className="flex-1 relative w-full h-full overflow-hidden">
        {/* Re-generation Alert Prompt Notification Banner */}
        {showRegeneratePrompt && (
          <div className="fixed top-20 left-1/2 -translate-x-1/2 z-[1100] bg-amber-500/95 text-slate-950 border border-amber-300 backdrop-blur-md px-4 py-2.5 rounded-xl shadow-2xl flex items-center gap-3 animate-in fade-in slide-in-from-top-4 duration-200">
            <AlertCircle className="w-5 h-5 shrink-0 text-slate-950" />
            <span className="text-xs font-semibold">
              Exclusion updated. Regenerate PV layout to update table placement.
            </span>
            <button
              onClick={() => handleGenerateLayout()}
              disabled={isGeneratingLayout}
              className="px-3 py-1 bg-slate-950 hover:bg-slate-900 text-amber-400 font-bold text-xs rounded-lg transition-colors flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
            >
              {isGeneratingLayout ? (
                <div className="w-3.5 h-3.5 border-2 border-amber-400/30 border-t-amber-400 rounded-full animate-spin" />
              ) : (
                <RefreshCw className="w-3.5 h-3.5" />
              )}
              <span>Regenerate PV Layout</span>
            </button>
            <button
              onClick={() => setShowRegeneratePrompt(false)}
              className="p-1 hover:bg-amber-600/30 rounded-lg transition-colors cursor-pointer text-slate-950"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        )}

        {/* Layer Control Toggle Buttons Floating Overlay */}
        <div className="fixed top-20 left-4 z-[900] flex items-center gap-2 bg-slate-900/90 backdrop-blur-md p-1.5 border border-slate-800 rounded-xl shadow-xl">
          <button
            onClick={() => setShowBoundary(!showBoundary)}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors cursor-pointer ${
              showBoundary
                ? 'bg-amber-500/20 border border-amber-500/40 text-amber-300'
                : 'bg-slate-800/50 border border-transparent text-slate-400 hover:text-white'
            }`}
          >
            {showBoundary ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
            <span>Boundary Layer</span>
          </button>

          <button
            onClick={() => setShowTables(!showTables)}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors cursor-pointer ${
              showTables
                ? 'bg-cyan-500/20 border border-cyan-500/40 text-cyan-300'
                : 'bg-slate-800/50 border border-transparent text-slate-400 hover:text-white'
            }`}
          >
            {showTables ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
            <span>Solar Tables Layer</span>
          </button>

          <button
            onClick={() => setShowExclusions(!showExclusions)}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors cursor-pointer ${
              showExclusions
                ? 'bg-rose-500/20 border border-rose-500/40 text-rose-300'
                : 'bg-slate-800/50 border border-transparent text-slate-400 hover:text-white'
            }`}
          >
            {showExclusions ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
            <span>Exclusions</span>
          </button>
        </div>

        {/* Left Floating Spatial Boundary Panel */}
        {showBoundaryModal && (
          <aside className="fixed top-20 left-4 bottom-4 z-[1000] w-80 md:w-96 bg-slate-900/95 backdrop-blur-xl border border-slate-800 rounded-2xl shadow-2xl p-5 flex flex-col gap-4 overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-slate-800">
              <div className="flex items-center gap-2 text-white font-bold text-sm">
                <Layers className="w-4 h-4 text-cyan-400" />
                <span>Spatial Boundary Ingestion</span>
              </div>
              <div className="flex items-center gap-2">
                <span className="text-[10px] font-mono px-2 py-0.5 rounded bg-cyan-500/10 border border-cyan-500/30 text-cyan-400">
                  PostGIS SRID 4326
                </span>
                <button
                  onClick={() => setShowBoundaryModal(false)}
                  className="p-1 rounded-lg hover:bg-slate-800 text-slate-400 hover:text-white transition-colors cursor-pointer"
                  title="Close Panel"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
            </div>

            {uploadMessage && (
              <div
                className={`p-3 rounded-lg border text-xs flex items-start gap-2.5 ${
                  uploadMessage.type === 'success'
                    ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300'
                    : 'bg-rose-500/10 border-rose-500/30 text-rose-300'
                }`}
              >
                {uploadMessage.type === 'success' ? (
                  <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
                ) : (
                  <AlertCircle className="w-4 h-4 text-rose-400 shrink-0 mt-0.5" />
                )}
                <span>{uploadMessage.text}</span>
              </div>
            )}

            {/* Quick Preset Button */}
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-300 uppercase tracking-wider">
                GeoJSON Boundary Input
              </span>
              <button
                type="button"
                onClick={() => setGeoJsonInput(SAMPLE_BOUNDARY_GEOJSON)}
                className="text-[10px] font-mono text-cyan-400 hover:text-cyan-300 underline cursor-pointer"
              >
                Load Sample Polygon
              </button>
            </div>

            {/* GeoJSON Code Textarea */}
            <textarea
              rows={8}
              value={geoJsonInput}
              onChange={(e) => setGeoJsonInput(e.target.value)}
              placeholder='Paste GeoJSON Polygon / MultiPolygon JSON string...'
              className="w-full p-3 bg-slate-950/90 border border-slate-800 focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 rounded-xl text-xs font-mono text-cyan-300 outline-none resize-none leading-relaxed"
            />

            {/* Upload File CTA */}
            <div className="flex items-center gap-2">
              <label className="flex-1 py-2 px-3 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-slate-300 text-xs font-medium rounded-lg transition-colors flex items-center justify-center gap-2 cursor-pointer">
                <Upload className="w-3.5 h-3.5 text-cyan-400" />
                <span>Upload GeoJSON File</span>
                <input type="file" accept=".json,.geojson" onChange={handleFileUpload} className="hidden" />
              </label>

              <button
                type="button"
                onClick={handleUploadBoundary}
                disabled={isUploading || !geoJsonInput.trim()}
                className="flex-1 py-2 px-3 bg-gradient-to-r from-amber-500 to-amber-600 hover:from-amber-400 hover:to-amber-500 text-slate-950 text-xs font-bold rounded-lg shadow-md shadow-amber-500/20 flex items-center justify-center gap-2 transition-all cursor-pointer disabled:opacity-50"
              >
                {isUploading ? (
                  <div className="w-4 h-4 border-2 border-slate-950/30 border-t-slate-950 rounded-full animate-spin" />
                ) : (
                  <>
                    <CheckCircle2 className="w-3.5 h-3.5" />
                    <span>Process PostGIS</span>
                  </>
                )}
              </button>
            </div>

            {/* Calculated Metrics Card */}
            {hasArea && (
              <div className="mt-2 p-3.5 bg-slate-950/80 border border-slate-800 rounded-xl">
                <span className="text-[10px] font-mono text-slate-400 uppercase tracking-widest block mb-1">
                  PostGIS Geodetic Usable Area
                </span>
                <div className="text-lg font-bold text-cyan-400 font-mono">
                  {areaHectares} <span className="text-xs text-slate-300 font-sans">Hectares</span>
                </div>
                <div className="text-xs text-slate-400 font-mono mt-0.5">
                  {areaSqmFormatted} m²
                </div>
              </div>
            )}
          </aside>
        )}

        {/* Exclusion Zone Ingestion Drawer / Modal */}
        {showExclusionModal && (
          <aside className="fixed top-20 left-4 md:left-96 bottom-4 z-[1000] w-80 md:w-96 bg-slate-900/95 backdrop-blur-xl border border-slate-800 rounded-2xl shadow-2xl p-5 flex flex-col gap-4 overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-slate-800">
              <div className="flex items-center gap-2 text-white font-bold text-sm">
                <Ban className="w-4 h-4 text-rose-400" />
                <span>Exclusion Zones Workbench</span>
              </div>
              <button
                onClick={() => setShowExclusionModal(false)}
                className="p-1 rounded-lg hover:bg-slate-800 text-slate-400 hover:text-white transition-colors cursor-pointer"
                title="Close Panel"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {exclusionMessage && (
              <div
                className={`p-3 rounded-lg border text-xs flex items-start gap-2.5 ${
                  exclusionMessage.type === 'success'
                    ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300'
                    : 'bg-rose-500/10 border-rose-500/30 text-rose-300'
                }`}
              >
                {exclusionMessage.type === 'success' ? (
                  <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
                ) : (
                  <AlertCircle className="w-4 h-4 text-rose-400 shrink-0 mt-0.5" />
                )}
                <span>{exclusionMessage.text}</span>
              </div>
            )}

            {/* List of Existing Exclusion Zones */}
            <div className="flex flex-col gap-2">
              <span className="text-xs font-semibold text-slate-300 uppercase tracking-wider">
                Configured Exclusions ({exclusions.length})
              </span>
              {exclusions.length === 0 ? (
                <div className="p-3 bg-slate-950/60 border border-slate-800/80 rounded-xl text-center text-xs text-slate-400">
                  No exclusion zones ingested yet.
                </div>
              ) : (
                <div className="flex flex-col gap-2 max-h-48 overflow-y-auto pr-1">
                  {exclusions.map((zone) => (
                    <div
                      key={zone.id}
                      className="p-3 bg-slate-950/80 border border-slate-800/80 rounded-xl flex items-center justify-between gap-3"
                    >
                      <div className="flex flex-col gap-0.5 min-w-0">
                        <div className="flex items-center gap-2">
                          <span className="font-bold text-xs text-white truncate">{zone.name}</span>
                          <span className="text-[9px] font-mono px-1.5 py-0.2 rounded bg-rose-500/10 border border-rose-500/30 text-rose-300">
                            {zone.type}
                          </span>
                        </div>
                        <span className="text-[10px] font-mono text-slate-400">
                          Buffer Setback: <strong className="text-cyan-400">{zone.setbackM}m</strong>
                        </span>
                      </div>
                      <button
                        onClick={() => handleDeleteExclusion(zone.id)}
                        className="p-1.5 bg-rose-500/10 hover:bg-rose-500/20 text-rose-400 hover:text-rose-300 border border-rose-500/30 rounded-lg transition-colors cursor-pointer shrink-0"
                        title="Delete Exclusion"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <hr className="border-slate-800" />

            {/* Form to Add New Exclusion Zone */}
            <form onSubmit={handleAddExclusion} className="flex flex-col gap-3">
              <span className="text-xs font-semibold text-slate-300 uppercase tracking-wider">
                Ingest New Exclusion Zone
              </span>

              <div>
                <label className="text-[11px] text-slate-300 block mb-1 font-medium">Exclusion Name</label>
                <input
                  type="text"
                  value={exclusionName}
                  onChange={(e) => setExclusionName(e.target.value)}
                  placeholder="e.g. Water Body / Wetland Exclusion"
                  className="w-full px-3 py-1.5 bg-slate-950/90 border border-slate-800 focus:border-rose-500 rounded-xl text-xs font-mono text-white outline-none"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-[11px] text-slate-300 block mb-1 font-medium">Exclusion Type</label>
                  <select
                    value={exclusionType}
                    onChange={(e) => setExclusionType(e.target.value)}
                    className="w-full px-2.5 py-1.5 bg-slate-950/90 border border-slate-800 focus:border-rose-500 rounded-xl text-xs text-rose-300 font-mono outline-none"
                  >
                    <option value="Water">Water Body</option>
                    <option value="Powerline">Powerline Corridor</option>
                    <option value="Road">Access Road</option>
                    <option value="Structure">Existing Structure</option>
                  </select>
                </div>

                <div>
                  <label className="text-[11px] text-slate-300 block mb-1 font-medium">Setback (m)</label>
                  <input
                    type="number"
                    value={exclusionSetbackM}
                    onChange={(e) => setExclusionSetbackM(Number(e.target.value))}
                    min={0}
                    max={100}
                    className="w-full px-2.5 py-1.5 bg-slate-950/90 border border-slate-800 focus:border-rose-500 rounded-xl text-xs font-mono text-white outline-none"
                  />
                </div>
              </div>

              <div className="flex items-center justify-between">
                <span className="text-[11px] text-slate-300 font-medium">GeoJSON Polygon</span>
                <button
                  type="button"
                  onClick={() => setExclusionGeoJsonInput(SAMPLE_EXCLUSION_GEOJSON)}
                  className="text-[10px] font-mono text-rose-400 hover:text-rose-300 underline cursor-pointer"
                >
                  Load Sample
                </button>
              </div>

              <textarea
                rows={5}
                value={exclusionGeoJsonInput}
                onChange={(e) => setExclusionGeoJsonInput(e.target.value)}
                placeholder='Paste Exclusion GeoJSON Polygon...'
                className="w-full p-2.5 bg-slate-950/90 border border-slate-800 focus:border-rose-500 rounded-xl text-xs font-mono text-rose-300 outline-none resize-none leading-relaxed"
                required
              />

              <div className="flex items-center gap-2">
                <label className="flex-1 py-1.5 px-2.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-slate-300 text-xs font-medium rounded-lg transition-colors flex items-center justify-center gap-1.5 cursor-pointer">
                  <Upload className="w-3.5 h-3.5 text-rose-400" />
                  <span>Upload File</span>
                  <input type="file" accept=".json,.geojson" onChange={handleExclusionFileUpload} className="hidden" />
                </label>

                <button
                  type="submit"
                  disabled={isCreatingExclusion || !exclusionGeoJsonInput.trim()}
                  className="flex-1 py-1.5 px-3 bg-gradient-to-r from-rose-500 to-rose-600 hover:from-rose-400 hover:to-rose-500 text-slate-950 text-xs font-bold rounded-lg shadow-md shadow-rose-500/20 flex items-center justify-center gap-1.5 transition-all cursor-pointer disabled:opacity-50"
                >
                  {isCreatingExclusion ? (
                    <div className="w-3.5 h-3.5 border-2 border-slate-950/30 border-t-slate-950 rounded-full animate-spin" />
                  ) : (
                    <>
                      <Plus className="w-3.5 h-3.5" />
                      <span>Ingest Exclusion</span>
                    </>
                  )}
                </button>
              </div>
            </form>
          </aside>
        )}

        {/* CAD Layout Configuration Sidebar */}
        <LayoutControls
          isOpen={showCadPanel}
          onClose={() => setShowCadPanel(false)}
          onGenerate={handleGenerateLayout}
          isGenerating={isGeneratingLayout}
          error={layoutError}
        />

        {/* Production Analytics Yield Modal */}
        <YieldModal
          isOpen={showYieldModal}
          onClose={() => setShowYieldModal(false)}
          data={yieldData}
          isLoading={isFetchingYield}
          error={yieldError}
        />

        {/* Fullscreen Satellite Map Container */}
        <div className="w-full h-full z-10">
          <MapContainer
            center={[18.7, 73.0]}
            zoom={14}
            zoomControl={false}
            className="w-full h-full"
          >
            {/* High-res Satellite Imagery Tiles */}
            <TileLayer
              attribution="&copy; Esri &mdash; Source: Esri, i-cubed, USDA, USGS, AEX, GeoEye, Getmapping, Aerogrid, IGN, IGP, UPR-EGP, and the GIS User Community"
              url="https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
              maxZoom={19}
            />

            {/* Dynamically Fit Bounds on Update */}
            <MapBoundsAdjuster
              boundaryGeoJson={showBoundary ? parsedBoundaryGeoJson : null}
              layoutGeoJson={showTables ? parsedLayoutGeoJson : null}
              exclusionGeoJsons={showExclusions ? parsedExclusionGeoJsons : []}
            />

            {/* Render Ingested Boundary Polygon */}
            {showBoundary && parsedBoundaryGeoJson && (
              <GeoJSON
                key={`boundary-${project.id}-${hasBoundary}`}
                data={parsedBoundaryGeoJson}
                style={{
                  color: '#f59e0b',
                  weight: 2,
                  fillColor: '#f59e0b',
                  fillOpacity: 0.25,
                }}
              />
            )}

            {/* Render Exclusion Zone Vector Layers */}
            {showExclusions &&
              exclusions.map((zone) => {
                const parsed = typeof zone.geoJson === 'string' ? JSON.parse(zone.geoJson) : zone.geoJson;
                if (!parsed) return null;
                return (
                  <GeoJSON
                    key={`exclusion-${zone.id}`}
                    data={parsed}
                    style={{
                      color: '#ef4444',
                      weight: 2,
                      fillColor: '#f87171',
                      fillOpacity: 0.4,
                    }}
                  />
                );
              })}

            {/* Render Generated Solar Tables Vector Layer */}
            {showTables && parsedLayoutGeoJson && activeLayout && (
              <GeoJSON
                key={`layout-${activeLayout.id}`}
                data={parsedLayoutGeoJson}
                style={{
                  color: '#0284c7',
                  weight: 1,
                  fillColor: '#38bdf8',
                  fillOpacity: 0.8,
                }}
              />
            )}
          </MapContainer>
        </div>
      </div>
    </div>
  );
};
