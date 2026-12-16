
import type { AnalysisReport } from '../types/analysis';

export async function analyzeFile(file: File): Promise<AnalysisReport> {
  const formData = new FormData();
  formData.append('file', file);

  const response = await fetch('/api/analysis', {
    method: 'POST',
    body: formData,
  });

  if (!response.ok) {
    const error = await response.text();
    throw new Error(error || 'Analysis failed');
  }

  return response.json() as Promise<AnalysisReport>;
}
