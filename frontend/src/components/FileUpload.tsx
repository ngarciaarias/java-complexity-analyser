
import { useState } from 'react';
import { analyzeFile } from '../services/analysisService';
import type { AnalysisReport } from '../types/analysis';

interface FileUploadProps {
  onAnalysisComplete: (report: AnalysisReport) => void;
}

function FileUpload({ onAnalysisComplete }: FileUploadProps) {
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const selectedFile = event.target.files?.[0] ?? null;

    setFile(selectedFile);
    setError(null);
  };

  const handleUpload = async () => {
    if (!file) {
      setError('Please select a Java file first.');
      return;
    }

    setLoading(true);
    setError(null);

    try {
      const report = await analyzeFile(file);
      onAnalysisComplete(report);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'An unexpected error occurred.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="file-upload">
      <h2>Analyze Java Code</h2>

      <input
        type="file"
        accept=".java"
        onChange={handleFileChange}
      />

      {file && <p>Selected file: {file.name}</p>}

      <button
        onClick={handleUpload}
        disabled={!file || loading}
      >
        {loading ? 'Analyzing...' : 'Analyze File'}
      </button>

      {error && <p className="error">{error}</p>}
    </div>
  );
}

export default FileUpload;
