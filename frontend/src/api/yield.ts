import axiosClient from './axiosClient';

export interface YieldData {
  specificYieldKwhPerKwp: number;
  performanceRatioPercent: number;
  annualGenerationGwh: number;
  monthlyGenerationMwh: Record<string, number>;
  totalLossesPercent: number;
}

export const getYield = async (projectId: string): Promise<YieldData> => {
  const response = await axiosClient.get<YieldData>(`/projects/${projectId}/yield`);
  return response.data;
};
