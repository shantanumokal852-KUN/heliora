import axiosClient from './axiosClient';

export interface LayoutParams {
  name?: string;
  moduleWattage?: number;
  moduleWidthM?: number;
  moduleLengthM?: number;
  modulesPerRow?: number;
  stringsOrRowsHigh?: number;
  tiltAngleDeg?: number;
  azimuthDeg?: number;
  pitchM?: number;
  tableGapM?: number;
  setbackM?: number;
}

export interface LayoutResponse {
  id: string;
  projectId: string;
  name?: string;
  moduleWattage: number;
  moduleWidthM: number;
  moduleLengthM: number;
  modulesPerRow: number;
  stringsOrRowsHigh: number;
  tiltAngleDeg: number;
  azimuthDeg: number;
  pitchM: number;
  tableGapM: number;
  setbackM: number;
  totalTables: number;
  totalModules: number;
  totalCapacityMwp: number;
  groundCoverageRatio: number;
  layoutGeoJson?: string;
  tablesGeoJson?: any;
  createdAt?: string;
}

export const generateLayout = async (projectId: string, config: LayoutParams): Promise<LayoutResponse> => {
  const response = await axiosClient.post<LayoutResponse>(`/projects/${projectId}/layouts/generate`, config);
  return response.data;
};

export const getActiveLayout = async (projectId: string): Promise<LayoutResponse> => {
  const response = await axiosClient.get<LayoutResponse>(`/projects/${projectId}/layouts/active`);
  return response.data;
};

export const exportLayoutDxf = async (projectId: string, filename: string): Promise<void> => {
  const response = await axiosClient.get(`/projects/${projectId}/layouts/export/dxf`, {
    responseType: 'blob',
  });
  const url = window.URL.createObjectURL(new Blob([response.data]));
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', `${filename}.dxf`);
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(url);
};
