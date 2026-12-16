
import { useEffect, useRef } from 'react';
import type { SourceRange } from '../types/analysis';
import './SourceViewer.css';

interface SourceViewerProps {
  sourceCode: string;
  selectedRange?: SourceRange | null;
  scrollToLine?: number | null;
}

function SourceViewer({
  sourceCode,
  selectedRange = null,
  scrollToLine = null,
}: SourceViewerProps) {
  const lines = sourceCode.split(/\r?\n/);

  const codeContainerRef = useRef<HTMLDivElement>(null);
  const lineRefs = useRef<Map<number, HTMLDivElement>>(new Map());

  // Scroll the code panel to the requested line whenever it changes.
  useEffect(() => {
    if (!scrollToLine) return;

    const container = codeContainerRef.current;
    const targetLine = lineRefs.current.get(scrollToLine);

    if (!container || !targetLine) return;

    const containerRect = container.getBoundingClientRect();
    const targetRect = targetLine.getBoundingClientRect();

    // Calculate the target line's position inside the scrollable container.
    const targetTop =
      container.scrollTop + targetRect.top - containerRect.top;

    // Position the line around the middle of the visible code panel.
    const scrollPosition =
      targetTop - container.clientHeight / 2 + targetLine.clientHeight / 2;

    container.scrollTo({
      top: Math.max(0, scrollPosition),
      behavior: 'smooth',
    });
  }, [scrollToLine, sourceCode]);

  return (
    <div className="source-viewer">
      <div className="source-code" ref={codeContainerRef}>
        {lines.map((line, index) => {
          const lineNumber = index + 1;

          const isHighlighted =
            selectedRange !== null &&
            lineNumber >= selectedRange.begin.line &&
            lineNumber <= selectedRange.end.line;

          return (
            <div
              key={lineNumber}
              ref={(element) => {
                if (element) {
                  lineRefs.current.set(lineNumber, element);
                } else {
                  lineRefs.current.delete(lineNumber);
                }
              }}
              className={`source-line ${
                isHighlighted ? 'highlighted' : ''
              }`}
            >
              <span className="line-number">{lineNumber}</span>
              <code>{line || ' '}</code>
            </div>
          );
        })}
      </div>
    </div>
  );
}

export default SourceViewer;
