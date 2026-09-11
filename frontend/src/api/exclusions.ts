import axiosClient from './axiosClient';

export interface ExclusionZone {
  id: string;
  name: string;
  type: string;
  setbackM: number;
  geoJson: any;
}

export interface CreateExclusionPayload {
  name: string;
  type: string;
  setbackM: number;
  geoJson: string;
}

export const getExclusions = async (projectId: string): Promise<ExclusionZone[]> => {
  const response = await axiosClient.get<ExclusionZone[]>(`/projects/${projectId}/exclusions`);
  return response.data;
};

export const createExclusion = async (
  projectId: string,
  data: CreateExclusionPayload
): Promise<ExclusionZone> => {
  const response = await axiosClient.post<ExclusionZone>(`/projects/${projectId}/exclusions`, data);
  return response.data;
};

export const deleteExclusion = async (projectId: string, exclusionId: string): Promise<void> => {
  await axiosClient.delete(`/projects/${projectId}/exclusions/${exclusionId}`);
};
