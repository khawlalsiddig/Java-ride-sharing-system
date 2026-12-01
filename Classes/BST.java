public class BST<K extends Comparable<K>, T> implements IBST<K, T> {

    private BSTNode<K, T> root;     // top of the tree
    private BSTNode<K, T> current;  // node reached by the last successful findKey / insert
    private int size;               // number of keys, updated by insert and removeKey
    private boolean removed;        // set by the recursive remove when a key was deleted

    // Creates an empty tree.
    public BST() {
        root = null;
        current = null;
        size = 0;
    }

    // O(1)
    @Override
    public boolean empty() {
        return root == null;
    }

    // O(1): reads the counter, no traversal.
    @Override
    public int size() {
        return size;
    }

    // Walks down from the root comparing with compareTo. O(h).
    @Override
    public boolean findKey(K key) {
        BSTNode<K, T> p = root;
        while (p != null) {
            int cmp = key.compareTo(p.key);
            if (cmp == 0) {
                current = p;
                return true;
            }
            p = (cmp < 0) ? p.left : p.right;
        }
        return false;
    }

    // Data of the current node. O(1).
    @Override
    public T retrieve() {
        return current.data;
    }

    // Inserts a new leaf, or fails without changes if the key exists. O(h).
    @Override
    public boolean insert(K key, T data) {
        BSTNode<K, T> newNode = new BSTNode<>(key, data);

        if (root == null) {
            root = newNode;
        } else {
            BSTNode<K, T> p = root;
            while (true) {
                int n = key.compareTo(p.key);
                if (n == 0)
                    return false;               //  key already exists, no change
                if (n < 0) {
                    if (p.left == null) { p.left = newNode; break; }
                    p = p.left;
                } else {
                    if (p.right == null) { p.right = newNode; break; }
                    p = p.right;
                }
            }
        }
        current = newNode;
        size++;
        return true;
    }

    // Removes the key if present. O(h).
    @Override
    public boolean removeKey(K key) {
        removed = false;
        root = remove(root, key);
        if (removed) {
            size--;
            current = root;   // the old current node may have been deleted
        }
        return removed;
    }

    // Recursive helper: removes the key from the subtree rooted at node and returns the new subtree root.
    private BSTNode<K, T> remove(BSTNode<K, T> node, K key) {
        if (node == null)
            return null;

        int n = key.compareTo(node.key);
        if (n < 0) {
            node.left = remove(node.left, key);
        } else if (n > 0) {
            node.right = remove(node.right, key);
        } else {
            removed = true;
            // Case 1 and 2: zero or one child -> replace the node by its child
            if (node.left == null)
                return node.right;
            if (node.right == null)
                return node.left;
            // Case 3: two children -> copy the in-order successor (smallest key
            // of the right subtree) here, then delete the successor
            BSTNode<K, T> min = node.right;
            while (min.left != null)
                min = min.left;
            node.key = min.key;
            node.data = min.data;
            node.right = remove(node.right, min.key);
        }
        return node;
    }

    // In-order traversal: data in increasing key order, no sorting needed. O(n).
    @Override
    public LinkedList<T> inOrder() {
        LinkedList<T> result = new LinkedList<T>();
        inOrder(root, result);
        return result;
    }

    // LinkedList.insert adds after the current node, so inserting in traversal order keeps the order.
    private void inOrder(BSTNode<K, T> node, LinkedList<T> out) {
        if (node == null)
            return;
        inOrder(node.left, out);
        out.insert(node.data);
        inOrder(node.right, out);
    }

    // Data of every node with low <= key <= high, in increasing key order. O(h + k).
    @Override
    public LinkedList<T> rangeSearch(K low, K high) {
        LinkedList<T> result = new LinkedList<T>();
        rangeSearch(root, low, high, result);
        return result;
    }

    private void rangeSearch(BSTNode<K, T> node, K low, K high, LinkedList<T> out) {
        if (node == null)
            return;
        boolean aboveLow = low.compareTo(node.key) <= 0;    // node.key >= low
        boolean belowHigh = high.compareTo(node.key) >= 0;  // node.key <= high

        if (aboveLow)                       // left subtree only holds keys < node.key
            rangeSearch(node.left, low, high, out);
        if (aboveLow && belowHigh)
            out.insert(node.data);
        if (belowHigh)                      // right subtree only holds keys > node.key
            rangeSearch(node.right, low, high, out);
    }

    // Number of nodes on the longest root-to-leaf path. O(n).
    @Override
    public int height() {
        return height(root);
    }

    private int height(BSTNode<K, T> node) {
        if (node == null)
            return 0;
        int hl = height(node.left);
        int hr = height(node.right);
        return 1 + (hl > hr ? hl : hr);
    }

    // Counts the nodes visited by a search for the key; does not touch current. O(h).
    @Override
    public int nbKeyComp(K key) {
        int count = 0;
        BSTNode<K, T> p = root;
        while (p != null) {
            count++;
            int cmp = key.compareTo(p.key);
            if (cmp == 0)
                break;
            p = (cmp < 0) ? p.left : p.right;
        }
        return count;
    }
}