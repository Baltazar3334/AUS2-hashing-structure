package Hashing;


/**
 * A class representing a singular node inside the trie tree dynamic hashing structure
 */
public class TreeNode {

    private TreeNode left;
    private TreeNode right;
    private TreeNode parent;
    private long blockOffset;   //(-1 pre vnutorny uzol)
    private int depth;

    /**
     * Constructor for the leaf node
     */
    public TreeNode(long blockOffset, int depth, TreeNode parent) {
        this.left = null;
        this.right = null;
        this.blockOffset = blockOffset;
        this.depth = depth;
        this.parent = parent;
    }

    /**
     * Constructor for the navigation node
     */
    public TreeNode(int depth, TreeNode parent) {
        this(-1, depth, parent);
    }

    /**
     * Returns if the node is leaf
     */
    public boolean isLeaf() {
        return left == null && right == null;
    }

    /**
     * Returns the corresponding child node
     */
    public TreeNode getChild(boolean bit) {
        return bit ? right : left;
    }

    /**
     * Getters and setter for the nodes two children
     */
    public TreeNode getLeft() {
        return left;
    }

    public void setLeft(TreeNode left) {
        this.left = left;
        if (left != null) {
            left.setParent(this);
        }
    }

    public TreeNode getRight() {
        return right;
    }

    public void setRight(TreeNode right) {
        this.right = right;
        if (right != null) {
            right.setParent(this);
        }
    }


    /**
     * Other Setters and getters
     */
    public TreeNode getParent() {
        return parent;
    }

    public void setParent(TreeNode parent) {
        this.parent = parent;
    }

    public long getBlockOffset() {
        return blockOffset;
    }

    public void setBlockOffset(long blockOffset) {
        this.blockOffset = blockOffset;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }
}
