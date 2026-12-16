
import { useState } from 'react';
import type {
    AnalysisReport,
    MethodMetrics,
    RefactoringHint,
    SourceRange,
} from '../types/analysis';
import SourceViewer from './SourceViewer';
import './ResultsDashboard.css';

interface ResultsDashboardProps {
    report: AnalysisReport;
    sourceCode: string;
}

interface MethodEntry {
    key: string;
    className: string;
    filePath: string;
    method: MethodMetrics;
}

const hintLabels: Record<RefactoringHint['hintType'], string> = {
    EXTRACT_METHOD: 'Extract Method',
    REDUCE_NESTING: 'Reduce Nesting',
    SIMPLIFY_CONDITIONALS: 'Simplify Conditionals',
};

function getFileName(path: string): string {
    return path.split(/[\\/]/).pop() ?? path;
}

function ResultsDashboard({ report, sourceCode }: ResultsDashboardProps) {
    // Build a single list of methods from all analyzed classes.
    const methods: MethodEntry[] = report.classes.flatMap((item) =>
        item.methods.map((method, index) => ({
            key: `${item.filePath}-${item.className}-${method.methodName}-${index}`,
            className: item.className,
            filePath: item.filePath,
            method,
        }))
    );

    // Highest-complexity methods appear first.
    methods.sort(
        (a, b) =>
            b.method.cyclomaticComplexity - a.method.cyclomaticComplexity
    );

    const [selectedMethodKey, setSelectedMethodKey] = useState<string | null>(
        methods[0]?.key ?? null
    );

    const [selectedHint, setSelectedHint] = useState<RefactoringHint | null>(
        null
    );

    const selectedMethod =
        methods.find((entry) => entry.key === selectedMethodKey) ?? methods[0];

    // Only show suggestions belonging to the selected method.
    const methodHints = selectedMethod
        ? report.hints.filter(
            (hint) => hint.methodName === selectedMethod.method.methodName
        )
        : [];

    const selectedRange: SourceRange | null =
        selectedHint?.sourceRange ?? null;

    const totalMethods = methods.length;

    function handleMethodSelect(key: string) {
        setSelectedMethodKey(key);
        setSelectedHint(null);
    }

    function handleHintSelect(hint: RefactoringHint) {
        setSelectedHint(hint);
    }
    const scrollToLine =
        selectedHint?.sourceRange?.begin.line ??
        selectedMethod?.method.startLine ??
        null;

    return (
        <div className="dashboard-layout">
            {/* LEFT SIDEBAR */}
            <aside className="dashboard-sidebar">
                <section className="sidebar-section">
                    <div className="sidebar-heading">
                        <h2>Methods</h2>
                        <span>Sorted by complexity</span>
                    </div>

                    {methods.length === 0 ? (
                        <p className="empty-state">No methods were found.</p>
                    ) : (
                        <div className="method-list">
                            {methods.map((entry) => {
                                const isSelected = entry.key === selectedMethod?.key;

                                return (
                                    <button
                                        type="button"
                                        key={entry.key}
                                        className={`method-item ${isSelected ? 'selected' : ''
                                            }`}
                                        onClick={() => handleMethodSelect(entry.key)}
                                    >
                                        <span className="method-name">
                                            {entry.method.methodName}()
                                        </span>

                                        <span className="method-meta">
                                            <span
                                                className={`complexity-badge ${entry.method.cyclomaticComplexity >= 10
                                                        ? 'high'
                                                        : entry.method.cyclomaticComplexity >= 5
                                                            ? 'medium'
                                                            : 'low'
                                                    }`}
                                            >
                                                CC {entry.method.cyclomaticComplexity}
                                            </span>

                                            <span className="method-class">
                                                {entry.className}
                                            </span>
                                        </span>
                                    </button>
                                );
                            })}
                        </div>
                    )}
                </section>

                <section className="sidebar-section hints-sidebar-section">
                    <div className="sidebar-heading">
                        <h2>Refactoring Hints</h2>
                        <span>{methodHints.length} identified issues</span>
                    </div>

                    {!selectedMethod ? (
                        <p className="empty-state">
                            Select a method to view its suggestions.
                        </p>
                    ) : methodHints.length === 0 ? (
                        <p className="empty-state">
                            No suggestions were generated for this method.
                        </p>
                    ) : (
                        <div className="hint-list">
                            {methodHints.map((hint, index) => {
                                const isSelected = selectedHint === hint;

                                return (
                                    <button
                                        type="button"
                                        key={`${hint.hintType}-${index}`}
                                        className={`hint-item ${isSelected ? 'selected' : ''
                                            }`}
                                        onClick={() => handleHintSelect(hint)}
                                    >
                                        <span className="hint-title">
                                            {hintLabels[hint.hintType]}
                                        </span>

                                        <span className="hint-description">
                                            {hint.message}
                                        </span>

                                        <span className="hint-location">
                                            {hint.sourceRange
                                                ? `Lines ${hint.sourceRange.begin.line}–${hint.sourceRange.end.line}`
                                                : hint.triggeringMetric}
                                        </span>
                                    </button>
                                );
                            })}
                        </div>
                    )}
                </section>
            </aside>

            {/* MAIN WORKSPACE */}
            <main className="dashboard-main">
                {selectedMethod ? (
                    <>
                        <header className="workspace-header">
                            <div>
                                <h1>{selectedMethod.method.methodName}()</h1>
                                <p>
                                    {getFileName(selectedMethod.filePath)} ·{' '}
                                    {selectedMethod.method.loc} lines
                                </p>
                            </div>
                        </header>

                        {/* METHOD METRICS */}
                        <section className="metric-grid">
                            <article className="metric-card">
                                <span className="metric-label">Complexity</span>
                                <strong className="metric-value complexity-value">
                                    {selectedMethod.method.cyclomaticComplexity}
                                </strong>
                            </article>

                            <article className="metric-card">
                                <span className="metric-label">Nesting</span>
                                <strong className="metric-value nesting-value">
                                    {selectedMethod.method.depth}
                                </strong>
                            </article>

                            <article className="metric-card">
                                <span className="metric-label">Hints</span>
                                <strong className="metric-value hints-value">
                                    {methodHints.length}
                                </strong>
                            </article>
                        </section>

                        {/* ADDITIONAL METHOD METRICS */}
                        <section className="additional-metrics">
                            <span>
                                <strong>{selectedMethod.method.branches}</strong> branches
                            </span>
                            <span>
                                <strong>{selectedMethod.method.loops}</strong> loops
                            </span>
                            <span>
                                <strong>{selectedMethod.method.paths.toLocaleString()}</strong>{' '}
                                estimated paths
                            </span>
                            <span>
                                <strong>{selectedMethod.method.score.toFixed(2)}</strong> score
                            </span>
                        </section>

                        {/* SOURCE VIEWER */}
                        <section className="source-section">
                            <div className="source-section-heading">
                                <h2>Source Code</h2>
                                <span>{getFileName(selectedMethod.filePath)}</span>
                            </div>

                            {selectedHint && !selectedRange && (
                                <p className="source-notice">
                                    This suggestion applies to the method generally and does
                                    not have a specific source location.
                                </p>
                            )}

                            {!selectedHint && (
                                <p className="source-instruction">
                                    Select a refactoring hint to highlight its source location.
                                </p>
                            )}

                            <SourceViewer
                                sourceCode={sourceCode}
                                selectedRange={selectedRange}
                                scrollToLine={scrollToLine}
                            />
                        </section>
                    </>
                ) : (
                    <div className="workspace-empty">
                        <h2>No method selected</h2>
                        <p>Upload a Java file containing methods to get started.</p>
                    </div>
                )}
            </main>
        </div>
    );
}

export default ResultsDashboard;
