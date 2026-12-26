import apiClient from './apiClient';

/**
 * Fetch all products
 * @returns {Promise<{status: boolean, message: string, data: any}>}
 */
export const getAllProducts = async () => {
  try {
    const response = await apiClient.get('/products');
    return {
      status: response.status,
      message: response.message || 'Products fetched successfully',
      data: response.data,
    };
  } catch (error) {
    return {
      status: false,
      message: error.message || 'Failed to fetch products',
      data: null,
    };
  }
};

/**
 * Add a new product with optional image files
 * @param {FormData|Object} productData - Product data (FormData if files, else JSON object)
 * @returns {Promise<{status: boolean, message: string, data: any}>}
 */
export const ADD_PRODUCT = async (productData) => {
  try {
    const isFormData = typeof FormData !== 'undefined' && productData instanceof FormData;
    const token = localStorage.getItem('token');

    // apiClient has application/json as its default Content-Type. Explicitly
    // unset it for FormData so Axios/the browser can add multipart/form-data
    // together with the required boundary.
    const config = isFormData
      ? { headers: { 'Content-Type': undefined, Authorization: `Bearer ${token}` } }
      : { headers: { Authorization: `Bearer ${token}` } };

    const response = await apiClient.post('/products', productData, config);
    return {
      status: response.status,
      message: response.message || 'Product added successfully',
      data: response.data,
    };
  } catch (error) {
    return {
      status: false,
      message: error.message || 'Failed to add product',
      data: null,
    };
  }
};

/**
 * Update product stock
 * @param {string|number} productId - Product ID
 * @param {number} stock - New stock quantity
 * @returns {Promise<{status: boolean, message: string, data: any}>}
 */
export const updateProductStock = async (productId, stock) => {
  try {
    const response = await apiClient.put(`/products/${productId}/stock`, { stock });
    return {
      status: response.status,
      message: response.message || 'Product stock updated',
      data: response.data,
    };
  } catch (error) {
    return {
      status: false,
      message: error.message || 'Failed to update stock',
      data: null,
    };
  }
};

/**
 * Delete a product
 * @param {string|number} productId - Product ID
 * @returns {Promise<{status: boolean, message: string, data: any}>}
 */
export const deleteProduct = async (productId) => {
  try {
    const token = localStorage.getItem('token');
    if (!token) {
      return {
        status: false,
        message: 'Please sign in before deleting a product.',
        data: null,
      };
    }
    const response = await apiClient.delete(`/products/${productId}`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    return {
      status: response.status,
      message: response.message || 'Product deleted successfully',
      data: response.data,
    };
  } catch (error) {
    return {
      status: false,
      message: error.message || 'Failed to delete product',
      data: null,
    };
  }
};

/**
 * Fetch a single product by ID
 * @param {string|number} productId - Product ID
 * @returns {Promise<{status: boolean, message: string, data: any}>}
 */
export const getProductById = async (productId) => {
  try {
    const response = await apiClient.get(`/products/${productId}`);
    return {
      status: response.status,
      message: response.message || 'Product fetched successfully',
      data: response.data,
    };
  } catch (error) {
    return {
      status: false,
      message: error.message || 'Failed to fetch product',
      data: null,
    };
  }
};

/** Toggle and persist a product's liked state. */
export const toggleProductLike = async (productId) => {
  try {
    const response = await apiClient.put(`/products/${productId}/like`);
    return {
      status: response.status,
      message: response.message || 'Product like updated',
      data: response.data,
    };
  } catch (error) {
    return {
      status: false,
      message: error.message || 'Failed to update product like',
      data: null,
    };
  }
};
