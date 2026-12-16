
import { useRef, useState } from 'react';
import { analyzeFile } from './services/analysisService';
import type { AnalysisReport } from './types/analysis';
import ResultsDashboard from './components/ResultsDashboard';
import './App.css';

interface SampleFile {
  name: string;
  filename: string;
  description: string;
  difficulty: string;
}

const sampleFiles: SampleFile[] = [
  {
    name: 'High Complexity',
    filename: 'HighComplexity.java',
    description: 'Nested loops and complex branching',
    difficulty: 'Advanced',
  },
  {
    name: 'Moderate Complexity',
    filename: 'ModerateComplexity.java',
    description: 'Conditional logic and multiple methods',
    difficulty: 'Intermediate',
  },
  {
    name: 'Clean Code',
    filename: 'CleanCode.java',
    description: 'Simple methods and straightforward logic',
    difficulty: 'Beginner',
  },
];

function App() {
  const [file, setFile] = useState<File | null>(null);
  const [selectedSample, setSelectedSample] = useState('');
  const [report, setReport] = useState<AnalysisReport | null>(null);
  const [sourceCode, setSourceCode] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [hasAnalyzedOnce, setHasAnalyzedOnce] = useState(false);

  const fileInputRef = useRef<HTMLInputElement>(null);

  const hasResults = report !== null && sourceCode !== null;

  function clearPreviousResults() {
    setReport(null);
    setSourceCode(null);
    setError(null);
  }

  function handleFileChange(
    event: React.ChangeEvent<HTMLInputElement>
  ) {
    const selectedFile = event.target.files?.[0] ?? null;

    if (!selectedFile) return;

    setFile(selectedFile);
    setSelectedSample('');
    clearPreviousResults();
  }

  async function handleSampleSelect(filename: string) {
    setSelectedSample(filename);
    setError(null);

    if (!filename) return;

    try {
      const response = await fetch(`/samples/${filename}`);

      if (!response.ok) {
        throw new Error(`Unable to load sample: ${filename}`);
      }

      const code = await response.text();
      const sampleFile = new File(
        [code],
        filename,
        { type: 'text/x-java' }
      );

      setFile(sampleFile);
      clearPreviousResults();

      // Reset the native file input so the same file can be selected again.
      if (fileInputRef.current) {
        fileInputRef.current.value = '';
      }
    } catch (err) {
      setSelectedSample('');
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to load sample file.'
      );
    }
  }

  async function handleSubmit() {
    if (!file || loading) return;

    setLoading(true);
    setError(null);
    clearPreviousResults();

    try {
      const [result, code] = await Promise.all([
        analyzeFile(file),
        file.text(),
      ]);

      setReport(result);
      setSourceCode(code);
      setHasAnalyzedOnce(true);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Something went wrong during analysis.'
      );
    } finally {
      setLoading(false);
    }
  }

  function openFilePicker() {
    fileInputRef.current?.click();
  }

  const fileSelectionControls = (
    <>
      <div className="sample-selector">
        <label htmlFor="sample-select">Try a demo</label>
        <select
          id="sample-select"
          value={selectedSample}
          onChange={(event) =>
            handleSampleSelect(event.target.value)
          }
          disabled={loading}
        >
          <option value="">Choose a sample...</option>
          {sampleFiles.map((sample) => (
            <option
              key={sample.filename}
              value={sample.filename}
            >
              {sample.name} — {sample.difficulty}
            </option>
          ))}
        </select>
      </div>

      <button
        type="button"
        className="file-picker"
        onClick={openFilePicker}
        disabled={loading}
      >
        <span className="file-picker-icon">
          <span aria-hidden="true">↑</span>
        </span>
        <span className="file-picker-text">
          <strong>Choose Java file</strong>
          <small>.java files only</small>
        </span>
      </button>

      {/* <input
        ref={fileInputRef}
        className="hidden-file-input"
        type="file"
        accept=".java"
        onChange={handleFileChange}
      /> */}
    </>
  );

  return (
    <main className="app-shell">
      <input
        ref={fileInputRef}
        className="hidden-file-input"
        type="file"
        accept=".java"
        onChange={handleFileChange}
      />
      {/* Application header */}
      <header className="app-header">
        <div className="app-brand">
          <div className="app-logo">JC</div>
          <div className="app-brand-text">
            <h1>Java Complexity Analyzer</h1>
            <p>
              Understand code complexity. Discover opportunities to refactor.
            </p>
          </div>
        </div>
      </header>

      {error && (
        <div className="error-banner" role="alert">
          <span aria-hidden="true">!</span>
          {error}
        </div>
      )}

      {/* Initial welcome screen */}
      {!hasAnalyzedOnce && (
        <section className="welcome-screen">
          <div className="welcome-panel">
            <div className="welcome-intro">
              <div className="welcome-icon">
                {'{ }'}
              </div>

              <h2>Explore your code's complexity</h2>

              <p>
                Upload a Java source file to analyze its structure,
                identify complex methods, and discover potential
                refactoring opportunities.
              </p>
            </div>

            <div className="welcome-features">
              <div className="welcome-feature">
                <span className="feature-number">01</span>
                <div>
                  <h3>Analyze complexity</h3>
                  <p>
                    Explore cyclomatic complexity, nesting depth,
                    and paths.
                  </p>
                </div>
              </div>

              <div className="welcome-feature">
                <span className="feature-number">02</span>
                <div>
                  <h3>Identify refactoring opportunities</h3>
                  <p>
                    Find methods and code sections that may benefit
                    from improvement.
                  </p>
                </div>
              </div>

              <div className="welcome-feature">
                <span className="feature-number">03</span>
                <div>
                  <h3>Explore your source code</h3>
                  <p>
                    Navigate suggestions and inspect the relevant
                    code directly.
                  </p>
                </div>
              </div>
            </div>

            <div className="welcome-footer">
              Select a <strong>.java</strong> file below to get started.
            </div>
          </div>

          {/* Separate file-selection panel */}
          <section className="file-selection-panel">
            <div className="file-selection-heading">
              <h2>Get started</h2>
              <p>
                Choose a sample file or upload your own Java source code.
              </p>
            </div>

            <div className="welcome-file-controls">
              {fileSelectionControls}
            </div>

            {file && (
              <div className="selected-file-message">
                <span className="selected-file-indicator" />
                <span>
                  Selected: <strong>{file.name}</strong>
                </span>
              </div>
            )}

            <button
              className="analyze-button"
              onClick={handleSubmit}
              disabled={!file || loading}
            >
              {loading ? (
                <>
                  <span className="loading-spinner" />
                  Analyzing...
                </>
              ) : (
                <>
                  <span aria-hidden="true">▶</span>
                  Analyze code
                </>
              )}
            </button>
          </section>
        </section>
      )}

      {/* Results workspace */}
      {hasAnalyzedOnce && (
        <section className="results-workspace">
          <div className="results-toolbar">
            <div className="active-file">
              <span className="active-file-icon" aria-hidden="true">
                {'</>'}
              </span>
              <div className="active-file-details">
                <strong>{file?.name ?? 'No file selected'}</strong>
                <span>
                  {loading
                    ? 'Analysis in progress...'
                    : hasResults
                      ? 'Analysis complete'
                      : 'Ready to analyze'}
                </span>
              </div>
            </div>

            <div className="results-toolbar-actions">
              <div className="toolbar-sample-selector">
                <select
                  aria-label="Choose another demo"
                  value={selectedSample}
                  onChange={(event) =>
                    handleSampleSelect(event.target.value)
                  }
                  disabled={loading}
                >
                  <option value="">Try another demo...</option>
                  {sampleFiles.map((sample) => (
                    <option
                      key={sample.filename}
                      value={sample.filename}
                    >
                      {sample.name} — {sample.difficulty}
                    </option>
                  ))}
                </select>
              </div>

              <button
                type="button"
                className="replace-file-button"
                onClick={openFilePicker}
                disabled={loading}
              >
                <span aria-hidden="true">↑</span>
                Replace file
              </button>

              <button
                className="analyze-button toolbar-analyze-button"
                onClick={handleSubmit}
                disabled={!file || loading}
              >
                {loading ? (
                  <>
                    <span className="loading-spinner" />
                    Analyzing...
                  </>
                ) : (
                  'Analyze'
                )}
              </button>
            </div>
          </div>

          {hasResults ? (
            <ResultsDashboard
              report={report}
              sourceCode={sourceCode}
            />
          ) : (
            <div className="pending-analysis">
              <div className="pending-analysis-icon">
                {loading ? (
                  <span className="loading-spinner" />
                ) : (
                  <span aria-hidden="true">{'</>'}</span>
                )}
              </div>

              <h2>
                {loading
                  ? 'Analyzing your code...'
                  : 'Your new file is ready'}
              </h2>

              <p>
                {loading
                  ? 'Please wait while the analyzer processes your Java source file.'
                  : 'Your previous results have been cleared. Select Analyze to generate results for this file.'}
              </p>

              {!loading && (
                <button
                  className="analyze-button"
                  onClick={handleSubmit}
                  disabled={!file}
                >
                  Analyze new file
                </button>
              )}
            </div>
          )}
        </section>
      )}
    </main>
  );
}

export default App;
