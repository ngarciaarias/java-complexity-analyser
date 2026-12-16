package com.example.analyzer.parsing;

import com.github.javaparser.ast.CompilationUnit;

import java.nio.file.Path;

public record ParsedFile(CompilationUnit compilationUnit, Path filepath ) {

}
