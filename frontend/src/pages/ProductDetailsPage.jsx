import { useCallback, useEffect, useState } from "react";
import { Alert } from "@mui/material";
import { ArrowLeft, Trash2 } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import ProductDetails from "../components/organisms/ProductDetails";
import CustomLoader from "../components/atoms/CustomLoader";
import useFetch from "../hooks/useFetch";
import { deleteProduct, getProductById } from "../services/api/productService";
import { useCartStore } from "../store/useCartStore";
import { useProductStore } from "../store/useProductStore";
import { useUserStore } from "../store/useUserStore";

const ProductDetailsPage = () => {
  const { productId } = useParams();
  const navigate = useNavigate();
  const user = useUserStore((state) => state.user);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState("");
  const addToCart = useCartStore((state) => state.addToCart);
  const isWishlisted = useProductStore((state) => state.likedProductIds.includes(String(productId)));
  const toggleProductLike = useProductStore((state) => state.toggleProductLike);
  const setProductLiked = useProductStore((state) => state.setProductLiked);
  const fetchProduct = useCallback(() => getProductById(productId), [productId]);
  const { data: product, loading, error, refetch } = useFetch(fetchProduct, [fetchProduct]);

  useEffect(() => {
    if (product) setProductLiked(product.id, Boolean(product.liked));
  }, [product, setProductLiked]);

  const handleBuyNow = () => {
    addToCart(product);
    navigate("/cart");
  };

  const storedUser = user || (() => {
    try {
      return JSON.parse(localStorage.getItem("user") || "null");
    } catch {
      return null;
    }
  })();
  const currentUserId = storedUser?.userId;
  const isAdmin = Array.isArray(storedUser?.roles)
    && storedUser.roles.some((role) => ["ADMIN", "ROLE_ADMIN"].includes(String(role).toUpperCase()));
  const canDelete = product && (
    isAdmin || (currentUserId != null && String(product.createdBy) === String(currentUserId))
  );

  const handleDelete = async () => {
    if (!canDelete || deleting || !window.confirm(`Delete "${product.name}"?`)) return;
    setDeleting(true);
    setDeleteError("");
    const response = await deleteProduct(product.id);
    if (response.status) {
      navigate("/", { replace: true });
    } else {
      setDeleteError(response.message);
      setDeleting(false);
    }
  };

  return (
    <main className="min-h-screen bg-gradient-to-br from-green-50 via-white to-emerald-50 px-5 py-10">
      <div className="mx-auto max-w-6xl">
        <button type="button" onClick={() => navigate(-1)} className="mb-6 flex items-center gap-2 font-semibold text-green-700 hover:text-green-900">
          <ArrowLeft size={19} /> Back to products
        </button>

        {loading && <div className="py-24"><CustomLoader color="success" /></div>}

        {!loading && error && (
          <div className="rounded-2xl border border-red-200 bg-white p-10 text-center shadow-sm">
            <h1 className="text-2xl font-bold text-gray-900">Product unavailable</h1>
            <p className="mt-2 text-gray-600">{error.message}</p>
            <button type="button" onClick={refetch} className="mt-5 font-semibold text-green-700 hover:underline">Try again</button>
          </div>
        )}

        {!loading && product && (
          <>
            {canDelete && (
              <div className="mb-4 flex justify-end">
                <button
                  type="button"
                  onClick={handleDelete}
                  disabled={deleting}
                  aria-label="Delete product"
                  className="inline-flex items-center gap-2 rounded-lg border border-red-200 bg-white px-4 py-2 font-semibold text-red-600 transition hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  <Trash2 size={18} />
                  {deleting ? "Deleting..." : "Delete product"}
                </button>
              </div>
            )}
            {deleteError && <Alert severity="error" className="mb-4">{deleteError}</Alert>}
            <ProductDetails
              product={product}
              isWishlisted={isWishlisted}
              onToggleWishlist={() => toggleProductLike(product.id)}
              onAddToCart={() => addToCart(product)}
              onBuyNow={handleBuyNow}
            />
          </>
        )}
      </div>
    </main>
  );
};

export default ProductDetailsPage;
