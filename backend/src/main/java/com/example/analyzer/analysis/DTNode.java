package com.example.analyzer.analysis;

import com.example.analyzer.analysis.cfg.CFGNode;
import com.github.javaparser.Range;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class DTNode {

    private final CFGNode cfgNode;
    private final List<DTNode> children;

    // Cached subtree data
    private List<CFGNode> cachedSubgraphNodes;
    private Integer cachedSubtreeSize;

    // Stores the computed complexity of this dominated subtree.
    private int subgraphComplexity;

    public DTNode(CFGNode cfgNode) {
        if (cfgNode == null) {
            throw new IllegalArgumentException("cfgNode cannot be null");
        }
        this.cfgNode = cfgNode;
        this.children = new ArrayList<>();
        this.cachedSubgraphNodes = null;
        this.cachedSubtreeSize = null;
        this.subgraphComplexity = 0;
         System.out.println(
        "DTNode created | CFG ID: " + cfgNode.getId()
        + " | Statements: " + cfgNode.getStatements().size()
        + " | Range: " + cfgNode.getRange()
    );
    }

    public CFGNode getCfgNode() {
        return cfgNode;
    }

    public List<DTNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    // add child based on condition
    // ignore null, self-links, and duplicates to keep the tree structure valid.
    public void addChild(DTNode child) {
        if (child == null || child == this || children.contains(child)) {
            return;
        }
        children.add(child);
        invalidateCaches();
    }

    // check the children is empty
    public boolean isLeaf() {
        return children.isEmpty();
    }

    // Compute once and reuse for later structural checks.
    public int getSubtreeSize() {
        if (cachedSubtreeSize == null) {
            cachedSubtreeSize = getSubgraphNodes().size();
        }
        return cachedSubtreeSize;
    }


    //Returns all CFG nodes in this dominator subtree, including this node itself.
    public List<CFGNode> getSubgraphNodes() {
        if (cachedSubgraphNodes != null) {
            return cachedSubgraphNodes;
        }

        Set<CFGNode> ordered = new LinkedHashSet<>();
        collectSubgraphNodes(this, ordered);

        cachedSubgraphNodes = Collections.unmodifiableList(new ArrayList<>(ordered));
        return cachedSubgraphNodes;
    }

    // collects CFG nodes from this dominator subtree.
    private void collectSubgraphNodes(DTNode node, Set<CFGNode> result) {
        if (node == null) {
            return;
        }

        result.add(node.getCfgNode());
        for (DTNode child : node.getChildren()) {
            collectSubgraphNodes(child, result);
        }
    }


    //Provides a source range for UI and hint linking.
    public Range getSourceRange() {
        if (cfgNode.getRange() != null) {
            return cfgNode.getRange();
        }

        if (cfgNode.getStatements() != null && !cfgNode.getStatements().isEmpty()) {
            return cfgNode.getStatements().get(0).getRange().orElse(null);
        }

        return null;
    }

    public int getSubgraphComplexity() {
        return subgraphComplexity;
    }

    // Keep the stored value positive.
    public void setSubgraphComplexity(int complexity) {
        this.subgraphComplexity = Math.max(0, complexity);
    }

    //Clears cached
    private void invalidateCaches() {
        this.cachedSubgraphNodes = null;
        this.cachedSubtreeSize = null;
    }

    @Override
    public String toString() {
        return "DTNode{" +
                "cfgNode=" + cfgNode +
                ", subtreeSize=" + getSubtreeSize() +
                ", subgraphComplexity=" + subgraphComplexity +
                '}';
    }
}