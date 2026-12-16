package com.example.analyzer.analysis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.analyzer.analysis.cfg.CFGNode;

public class DominatorTree {
    private final List<CFGNode> cfgNodes;
    private final CFGNode entry;

    // Dominator set of each node.
    private final Map<CFGNode, Set<CFGNode>> domSets;

    // Immediate dominator of each node.
    private final Map<CFGNode, CFGNode> immediateDominators;

    // Direct lookup from CFG node to DT node after build().
    private final Map<CFGNode, DTNode> dtNodeMap;

    private DTNode root;
    private boolean built;


    // Store a defensive copy so the internal analysis state is stable
    public DominatorTree(List<CFGNode> cfgNodes) {
        if (cfgNodes == null || cfgNodes.isEmpty()) {
            throw new IllegalArgumentException("cfgNodes cannot be null or empty");
        }

        this.cfgNodes = Collections.unmodifiableList(new ArrayList<>(cfgNodes));
        this.entry = findEntryNode(this.cfgNodes);
        this.domSets = new LinkedHashMap<>();
        this.immediateDominators = new LinkedHashMap<>();
        this.dtNodeMap = new LinkedHashMap<>();
        this.built = false;
    }

    // Finds the logical CFG entry node without relying on list index.
    private CFGNode findEntryNode(List<CFGNode> nodes) {
        CFGNode fallback = null;

        for (CFGNode node : nodes) {
            boolean hasNoParents = node.getParents() == null || node.getParents().isEmpty();
            boolean hasChildren = node.getChildren() != null && !node.getChildren().isEmpty();

            if (hasNoParents && hasChildren) {
                return node;
            }

            if (hasNoParents && fallback == null) {
                fallback = node;
            }
        }

        if (fallback != null) {
            return fallback;
        }

        throw new IllegalStateException("No CFG entry node found.");
    }


    public void build() {
        domSets.clear();
        immediateDominators.clear();
        dtNodeMap.clear();
        root = null;

        computeDomSets();
        computeImmediateDominators();
        buildTree();
        built = true;
        System.out.println("Dominator tree built: " + this.isBuilt());
        System.out.println("Root exists: " + (this.getRoot() != null));

        this.printTree();
    }

    public boolean isBuilt() {
        return built;
    }

    public DTNode getRoot() {
        return root;
    }

    public CFGNode getEntry() {
        return entry;
    }

    public Map<CFGNode, Set<CFGNode>> getDomSets() {
        return Collections.unmodifiableMap(domSets);
    }

    public Map<CFGNode, CFGNode> getImmediateDominators() {
        return Collections.unmodifiableMap(immediateDominators);
    }

    public DTNode getDTNode(CFGNode cfgNode) {
        return dtNodeMap.get(cfgNode);
    }

    //Iteratively computes dominator sets.
    private void computeDomSets() {
        for (CFGNode node : cfgNodes) {
            if (node.equals(entry)) {
                Set<CFGNode> entrySet = new HashSet<>();
                entrySet.add(entry);
                domSets.put(node, entrySet);
            } else {
                domSets.put(node, new HashSet<>(cfgNodes));
            }
        }

        boolean changed = true;
        while (changed) {
            changed = false;

            for (CFGNode node : cfgNodes) {
                if (node.equals(entry)) {
                    continue;
                }

                List<CFGNode> parents = node.getParents();
                Set<CFGNode> newDom = null;

                if (parents != null && !parents.isEmpty()) {
                    for (CFGNode parent : parents) {
                        Set<CFGNode> parentDom = domSets.get(parent);
                        if (parentDom == null) {
                            continue;
                        }

                        if (newDom == null) {
                            newDom = new HashSet<>(parentDom);
                        } else {
                            newDom.retainAll(parentDom);
                        }
                    }
                }

                if (newDom == null) {
                    newDom = new HashSet<>();
                }

                // Every node dominates itself.
                newDom.add(node);

                if (!newDom.equals(domSets.get(node))) {
                    domSets.put(node, newDom);
                    changed = true;
                }
            }
        }
    }

    //Computes immediate dominators from the full dominator sets
    private void computeImmediateDominators() {
        for (CFGNode node : cfgNodes) {
            if (node.equals(entry)) {
                immediateDominators.put(node, null);
                continue;
            }

            Set<CFGNode> strictDominators = new HashSet<>(domSets.get(node));
            strictDominators.remove(node);

            CFGNode bestCandidate = null;

            for (CFGNode candidate : strictDominators) {
                boolean isImmediate = true;

                for (CFGNode other : strictDominators) {
                    if (other.equals(candidate)) {
                        continue;
                    }

                    Set<CFGNode> otherDomSet = domSets.get(other);

                    if (otherDomSet != null && otherDomSet.contains(candidate)) {
                        isImmediate = false;
                        break;
                    }
                }

                if (isImmediate) {
                    bestCandidate = candidate;
                    break;
                }
            }

            immediateDominators.put(node, bestCandidate);
        }
    }

    //Builds the explicit dominator tree

    private void buildTree() {
        for (CFGNode cfgNode : cfgNodes) {
            dtNodeMap.put(cfgNode, new DTNode(cfgNode));
        }

        root = dtNodeMap.get(entry);

        for (CFGNode node : cfgNodes) {
            if (node.equals(entry)) {
                continue;
            }

            CFGNode parent = immediateDominators.get(node);
            if (parent != null) {
                DTNode parentDT = dtNodeMap.get(parent);
                DTNode childDT = dtNodeMap.get(node);

                if (parentDT != null && childDT != null) {
                    parentDT.addChild(childDT);
                }
            }
        }
    }

    // Debug helper
    public void printDomSets() {
        for (CFGNode node : cfgNodes) {
            System.out.println("Node: " + node + " -> dom: " + domSets.get(node));
        }
    }

    // Debug helper
    public void printImmediateDominators() {
        for (CFGNode node : cfgNodes) {
            System.out.println("Node: " + node + " -> idom: " + immediateDominators.get(node));
        }
    }

    // Debug helper
    public void printTree() {
        if (root == null) {
            System.out.println("Dominator tree has not been built yet.");
            return;
        }
        printTreeRecursive(root, 0);
    }

    private void printTreeRecursive(DTNode node, int depth) {
        System.out.println("  ".repeat(depth) + node.getCfgNode());
        for (DTNode child : node.getChildren()) {
            printTreeRecursive(child, depth + 1);
        }
    }
}