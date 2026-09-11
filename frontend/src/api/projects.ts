import axiosClient from './axiosClient';

export interface Project {
  id: string;
  name: string;
  description?: string;
  targetCapacityMw?: number;
  location?: string;
  status: string;
  usableAreaSqm?: number;
  boundaryGeoJson?: string;
  createdAt?: string;
}

export interface CreateProjectPayload {
  name: string;
  description?: string;
  location?: string;
  targetCapacityMw: number;
}

export const getProjects = async (): Promise<Project[]> => {
  const response = await axiosClient.get<Project[]>('/projects');
  return response.data;
};

export const getProjectById = async (id: string): Promise<Project> => {
  const response = await axiosClient.get<Project>(`/projects/${id}`);
  return response.data;
};

export const createProject = async (data: CreateProjectPayload): Promise<Project> => {
  const response = await axiosClient.post<Project>('/projects', data);
  return response.data;
};

export const uploadBoundary = async (id: string, geoJson: string): Promise<Project> => {
  const response = await axiosClient.post<Project>(`/projects/${id}/boundary`, { geoJson });
  return response.data;
};
