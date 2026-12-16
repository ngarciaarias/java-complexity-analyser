package com.example.analyzer.analysis.cfg;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.stmt.*;
import com.github.javaparser.ast.expr.Expression;
import java.util.*;

public class CFGBuilder {

    private final List<CFGNode> nodes = new ArrayList<>();
    private int nextId = 0;
    private int edgeCount = 0;
    private int currentDepth = 0;

    private final Deque<CFGNode> breakTargets = new ArrayDeque<>();
    private final Deque<CFGNode> continueTargets = new ArrayDeque<>();

    private final CFGNode exitNode;

    private CFGBuilder() {
        this.exitNode = createNode(); // Virtual EXIT node
    }

    private CFGNode createNode() {
        CFGNode node = new CFGNode(nextId++, currentDepth);
        nodes.add(node);
        return node;
    }

    // links two nodes together and increases the edge count
    private void linkNodes(CFGNode n1, CFGNode n2) {
        if (n1 == null || n2 == null) return;
        if (!n1.getChildren().contains(n2)) {
            n1.getChildren().add(n2);
            n2.getParents().add(n1);
            edgeCount++;
        }
    }

    // Builds a CFG graph from method declaration AST
    // returns the nodes, edge count, and node count in a CFGResult record
    public static CFGResult build(MethodDeclaration method) {
        CFGBuilder builder = new CFGBuilder();
        CFGNode entryNode = builder.createNode();
        
        CFGNode lastNode = entryNode;
        if (method.getBody().isPresent()) {
            lastNode = builder.processStatement(method.getBody().get(), entryNode);
        }
        
        if (lastNode != null) {
            builder.linkNodes(lastNode, builder.exitNode);
        }

        return new CFGResult(builder.nodes, builder.edgeCount, builder.nodes.size());
    }

    private CFGNode processStatement(Statement stmt, CFGNode current) {
       // orchestrates the visits for each type of statement (if, while, for, for each, switch, return
        if (stmt instanceof BlockStmt) {
            CFGNode last = current;
            for (Statement s : ((BlockStmt) stmt).getStatements()) {
                last = processStatement(s, last);
                if (last == null) break; // unreachable
            }
            return last;
        } else if (stmt instanceof IfStmt) {
            return visitIf((IfStmt) stmt, current);
        } else if (stmt instanceof WhileStmt) {
            return visitWhile((WhileStmt) stmt, current);
        } else if (stmt instanceof ForStmt) {
            return visitFor((ForStmt) stmt, current);
        } else if (stmt instanceof ForEachStmt) {
            return visitForEach((ForEachStmt) stmt, current);
        } else if (stmt instanceof DoStmt) {
            return visitDo((DoStmt) stmt, current);
        } else if (stmt instanceof SwitchStmt) {
            return visitSwitch((SwitchStmt) stmt, current);

        // handles return statements by linking the current node with its return node (same thing with break statements)
        } else if (stmt instanceof ReturnStmt) {
            CFGNode retNode = createNode();
            retNode.getStatements().add(stmt);
            linkNodes(current, retNode);
            linkNodes(retNode, exitNode);
            return null; // No sequential flow after return
        } else if (stmt instanceof BreakStmt) {
            CFGNode breakNode = createNode();
            breakNode.getStatements().add(stmt);
            linkNodes(current, breakNode);
            if (!breakTargets.isEmpty()) {
                linkNodes(breakNode, breakTargets.peek());
            }
            return null;
        } else if (stmt instanceof ContinueStmt) {
            CFGNode contNode = createNode();
            contNode.getStatements().add(stmt);
            linkNodes(current, contNode);
            if (!continueTargets.isEmpty()) {
                linkNodes(contNode, continueTargets.peek());
            }
            return null;
        } else {
            // Basic statement
            //CFGNode stmtNode = createNode();
            //stmtNode.getStatements().add(stmt);
            CFGNode stmtNode = createNodeWithStatement(stmt);
            linkNodes(current, stmtNode);
            return stmtNode;
        }
    }

    private CFGNode visitIf(IfStmt stmt, CFGNode current) {
        CFGNode ifNode = createNodeWithStatement(stmt);
       // ifNode.getStatements().add(stmt);
        linkNodes(current, ifNode);

        CFGNode joinNode = createNode();
        
        // Then branch
        enterBlock();
        CFGNode thenLast = processStatement(stmt.getThenStmt(), ifNode);
        if (thenLast != null) {
            linkNodes(thenLast, joinNode);
        }
        exitBlock();

        // Else branch
        enterBlock();
        if (stmt.getElseStmt().isPresent()) {
            CFGNode elseLast = processStatement(stmt.getElseStmt().get(), ifNode);
            if (elseLast != null) {
                linkNodes(elseLast, joinNode);
            }
        } else {
            linkNodes(ifNode, joinNode);
        }
        exitBlock();

        return joinNode;
    }

    private CFGNode visitWhile(WhileStmt stmt, CFGNode current) {
        CFGNode condNode = createNodeWithStatement(stmt);
        //condNode.getStatements().add(stmt);
        linkNodes(current, condNode);

        CFGNode exitLoopNode = createNode();
        
        breakTargets.push(exitLoopNode);
        continueTargets.push(condNode);
        
        enterBlock();
        CFGNode bodyLast = processStatement(stmt.getBody(), condNode);
        if (bodyLast != null) {
            linkNodes(bodyLast, condNode);
        }
        exitBlock();

        breakTargets.pop();
        continueTargets.pop();

        linkNodes(condNode, exitLoopNode);
        return exitLoopNode;
    }

    private CFGNode visitFor(ForStmt stmt, CFGNode current) {
        // Init
        CFGNode last = current;
        for (Expression init : stmt.getInitialization()) {
            CFGNode initNode = createNode();
            linkNodes(last, initNode);
            last = initNode;
        }

        CFGNode condNode = createNodeWithStatement(stmt);
        //condNode.getStatements().add(stmt);
        linkNodes(last, condNode);

        CFGNode updateNode = createNode();
        // updates are expressions too.
        
        CFGNode exitLoopNode = createNode();

        breakTargets.push(exitLoopNode);
        continueTargets.push(updateNode);

        enterBlock();
        CFGNode bodyLast = processStatement(stmt.getBody(), condNode);
        if (bodyLast != null) {
            linkNodes(bodyLast, updateNode);
        }
        exitBlock();

        linkNodes(updateNode, condNode);
        linkNodes(condNode, exitLoopNode);

        breakTargets.pop();
        continueTargets.pop();

        return exitLoopNode;
    }

    private CFGNode visitForEach(ForEachStmt stmt, CFGNode current) {
        CFGNode condNode = createNodeWithStatement(stmt);
        //condNode.getStatements().add(stmt);
        linkNodes(current, condNode);

        CFGNode exitLoopNode = createNode();
        
        breakTargets.push(exitLoopNode);
        continueTargets.push(condNode);

        enterBlock();
        CFGNode bodyLast = processStatement(stmt.getBody(), condNode);
        if (bodyLast != null) {
            linkNodes(bodyLast, condNode);
        }
        exitBlock();

        breakTargets.pop();
        continueTargets.pop();

        linkNodes(condNode, exitLoopNode);
        return exitLoopNode;
    }

    private CFGNode visitDo(DoStmt stmt, CFGNode current) {
        CFGNode bodyEntry = createNode();
        linkNodes(current, bodyEntry);

        CFGNode condNode = createNodeWithStatement(stmt);
        //condNode.getStatements().add(stmt);

        CFGNode exitLoopNode = createNode();

        breakTargets.push(exitLoopNode);
        continueTargets.push(condNode);

        enterBlock();
        CFGNode bodyLast = processStatement(stmt.getBody(), bodyEntry);
        if (bodyLast != null) {
            linkNodes(bodyLast, condNode);
        } else {
            // body ends in return/break/continue
            // If it was continue, it already linked to condNode.
            // If it was break, it already linked to exitLoopNode.
        }
        exitBlock();

        linkNodes(condNode, bodyEntry);
        linkNodes(condNode, exitLoopNode);

        breakTargets.pop();
        continueTargets.pop();

        return exitLoopNode;
    }

    private CFGNode visitSwitch(SwitchStmt stmt, CFGNode current) {
        CFGNode switchNode = createNodeWithStatement(stmt);
        //switchNode.getStatements().add(stmt);
        linkNodes(current, switchNode);

        CFGNode exitSwitchNode = createNode();
        breakTargets.push(exitSwitchNode);

        enterBlock();
        for (SwitchEntry entry : stmt.getEntries()) {
            CFGNode entryNode = createNode();
            linkNodes(switchNode, entryNode);
            CFGNode last = entryNode;
            for (Statement s : entry.getStatements()) {
                last = processStatement(s, last);
                if (last == null) break;
            }
            if (last != null) {
                // fallthrough or end of case without break
                linkNodes(last, exitSwitchNode); 
            }
        }
        exitBlock();

        breakTargets.pop();
        return exitSwitchNode;
    }

    private void enterBlock() {
        currentDepth++;
    }

    private void exitBlock() {
        currentDepth--;
    }

    private CFGNode createNodeWithStatement(Statement stmt) {
    CFGNode node = createNode();
    node.getStatements().add(stmt);

    stmt.getRange().ifPresent(node::setRange);

    System.out.println(
        "CFG Node ID: " + node.getId()
        + " | Statement: " + stmt.getClass().getSimpleName()
        + " | AST Range: " + stmt.getRange()
        + " | CFG Range: " + node.getRange()
    );

    return node;
}

    // a record for storing result information of the CFG
    public record CFGResult(java.util.List<CFGNode> nodes, int edgeCount, int nodeCount) {}
}
