
public class BST<K extends Comparable<K>, T>
        implements IBST<K, T> {

    private BSTNode<K, T> root;
    private BSTNode<K, T> current;
    private int count;

    public BST() {
        root = null;
        current = null;
        count = 0;
    }

    @Override
    public boolean empty() {
        return root == null;
    }

    @Override
    public int size() {
        return count;
    }

    @Override
    public boolean findKey(K key) {
        BSTNode<K, T> p = root;

        while (p != null) {
            int cmp = key.compareTo(p.key);

            if (cmp == 0) {
                current = p;
                return true;
            }

            if (cmp < 0)
                p = p.left;
            else
                p = p.right;
        }

        return false;
    }

    @Override
    public T retrieve() {
        return current.data;
    }

    @Override
    public boolean insert(K key, T data) {
        BSTNode<K, T> p = root;
        BSTNode<K, T> parent = null;
        int cmp = 0;

        while (p != null) {
            cmp = key.compareTo(p.key);

            if (cmp == 0)
                return false;

            parent = p;

            if (cmp < 0)
                p = p.left;
            else
                p = p.right;
        }

        BSTNode<K, T> node = new BSTNode<>(key, data);

        if (parent == null)
            root = node;
        else if (cmp < 0)
            parent.left = node;
        else
            parent.right = node;

        current = node;
        count++;
        return true;
    }

    @Override
    public boolean removeKey(K key) {
        BSTNode<K, T> p = root;
        BSTNode<K, T> parent = null;

        while (p != null) {
            int cmp = key.compareTo(p.key);

            if (cmp == 0)
                break;

            parent = p;

            if (cmp < 0)
                p = p.left;
            else
                p = p.right;
        }

        if (p == null)
            return false;

        // Node with two children
        if (p.left != null && p.right != null) {
            BSTNode<K, T> successor = p.right;
            BSTNode<K, T> successorParent = p;

            while (successor.left != null) {
                successorParent = successor;
                successor = successor.left;
            }

            p.key = successor.key;
            p.data = successor.data;

            parent = successorParent;
            p = successor;
        }

        // Node with one child or no children
        BSTNode<K, T> child;

        if (p.left != null)
            child = p.left;
        else
            child = p.right;

        if (parent == null)
            root = child;
        else if (parent.left == p)
            parent.left = child;
        else
            parent.right = child;

        count--;
        current = null;
        return true;
    }

    @Override
    public LinkedList<T> inOrder() {
        LinkedList<T> result = new LinkedList<>();
        inOrder(root, result);
        return result;
    }

    private void inOrder(BSTNode<K, T> node,
                         LinkedList<T> result) {
        if (node == null)
            return;

        inOrder(node.left, result);
        result.insert(node.data);
        inOrder(node.right, result);
    }

    @Override
    public LinkedList<T> rangeSearch(K low, K high) {
        LinkedList<T> result = new LinkedList<>();

        if (low.compareTo(high) <= 0)
            rangeSearch(root, low, high, result);

        return result;
    }

    private void rangeSearch(BSTNode<K, T> node,
                             K low, K high,
                             LinkedList<T> result) {
        if (node == null)
            return;

        int lowCmp = low.compareTo(node.key);
        int highCmp = high.compareTo(node.key);

        if (lowCmp < 0)
            rangeSearch(node.left, low, high, result);

        if (lowCmp <= 0 && highCmp >= 0)
            result.insert(node.data);

        if (highCmp > 0)
            rangeSearch(node.right, low, high, result);
    }

    @Override
    public int height() {
        return height(root);
    }

    private int height(BSTNode<K, T> node) {
        if (node == null)
            return 0;

        return 1 + Math.max(
            height(node.left),
            height(node.right)
        );
    }

    @Override
    public int nbKeyComp(K key) {
        int comparisons = 0;
        BSTNode<K, T> p = root;

        while (p != null) {
            comparisons++;
            int cmp = key.compareTo(p.key);

            if (cmp == 0)
                break;

            if (cmp < 0)
                p = p.left;
            else
                p = p.right;
        }

        return comparisons;
    }
}
