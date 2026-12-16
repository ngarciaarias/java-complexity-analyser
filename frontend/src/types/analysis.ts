
export interface AnalysisReport {
  classes: ClassMetrics[];
  hints: RefactoringHint[];
  overallScore: number;
}

export interface ClassMetrics {
  className: string;
  filePath: string;
  methods: MethodMetrics[];
  classScore: number;
}

export interface MethodMetrics {
  methodName: string;
  loc: number;
  loops: number;
  branches: number;
  depth: number;
  cyclomaticComplexity: number;
  paths: number;
  score: number;
  startLine: number;
  filePath: string;
}

export interface RefactoringHint {
  methodName: string;
  hintType: HintType;
  message: string;
  sourceRange: SourceRange | null;
  triggeringMetric: string;
}

export type HintType =
  | 'EXTRACT_METHOD'
  | 'REDUCE_NESTING'
  | 'SIMPLIFY_CONDITIONALS';

export interface SourcePosition {
  line: number;
  column: number;
}

export interface SourceRange {
  begin: SourcePosition;
  end: SourcePosition;
  lineCount?: number;
}
