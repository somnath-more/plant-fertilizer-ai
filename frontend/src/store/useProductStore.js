import { create } from "zustand";
import { persist } from "zustand/middleware";
import { toggleProductLike as saveProductLike } from "../services/api/productService";

export const useProductStore = create(
  persist(
    (set) => ({
      likedProductIds: [],
      setProductLiked: (productId, liked) =>
        set((state) => {
          const normalizedId = String(productId);
          const likedProductIds = state.likedProductIds.map(String).filter((id) => id !== normalizedId);
          return { likedProductIds: liked ? [...likedProductIds, normalizedId] : likedProductIds };
        }),
      toggleProductLike: (productId) =>
        saveProductLike(productId).then((response) => {
          if (response.status && response.data) {
            set((state) => {
              const normalizedId = String(productId);
              const likedProductIds = state.likedProductIds.map(String).filter((id) => id !== normalizedId);
              return {
                likedProductIds: response.data.liked ? [...likedProductIds, normalizedId] : likedProductIds,
              };
            });
          }
          return response;
        }),
    }),
    { name: "liked-products" }
  )
);
