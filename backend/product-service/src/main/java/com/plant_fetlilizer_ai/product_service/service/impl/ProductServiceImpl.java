package com.plant_fetlilizer_ai.product_service.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plant_fetlilizer_ai.product_service.client.AuthClient;
import com.plant_fetlilizer_ai.product_service.client.ImageStorageClient;
import com.plant_fetlilizer_ai.product_service.config.ProductMapper;
import com.plant_fetlilizer_ai.product_service.constants.Messages;
import com.plant_fetlilizer_ai.product_service.dto.ProductRequest;
import com.plant_fetlilizer_ai.product_service.dto.ProductResponseDto;
import com.plant_fetlilizer_ai.product_service.exception.CustomException;
import com.plant_fetlilizer_ai.product_service.model.Product;
import com.plant_fetlilizer_ai.product_service.repository.ProductRepository;
import com.plant_fetlilizer_ai.product_service.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.cache.CacheManager;
import org.springframework.cache.Cache;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ObjectMapper objectMapper;
    private final ImageStorageClient imageStorageClient;
    private final AuthClient authClient;
    private final CacheManager cacheManager;

    public ProductServiceImpl(ProductRepository productRepository, ProductMapper productMapper,
                              ObjectMapper objectMapper, ImageStorageClient imageStorageClient,
                              AuthClient authClient, CacheManager cacheManager) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.objectMapper = objectMapper;
        this.imageStorageClient = imageStorageClient;
        this.authClient = authClient;
        this.cacheManager = cacheManager;
    }

    @Override
    public List<ProductResponseDto> getAllProducts() {
        Cache cache = cacheManager.getCache("products-all");
        if (cache != null) {
            try {
                Cache.ValueWrapper cachedValue = cache.get("products:all:v1");
                if (cachedValue != null && cachedValue.get() instanceof List<?> cachedList) {
                    @SuppressWarnings("unchecked")
                    List<ProductResponseDto> cachedProducts = (List<ProductResponseDto>) cachedList;
                    log.info("Product list cache hit; returning {} cached products", cachedProducts.size());
                    return cachedProducts;
                }
                log.info("Product list cache miss; loading products from the database");
            } catch (RuntimeException exception) {
                log.warn("Product list cache read failed; loading products from the database", exception);
            }
        } else {
            log.warn("Product list cache 'products-all' is not configured; loading products from the database");
        }
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        List<Product> products = productRepository.findAll(sort);
        List<ProductResponseDto> response = includeCreatorNames(products);
        if (cache != null) {
            try {
                cache.put("products:all:v1", response);
                log.info("Loaded {} products and stored them in the cache", response.size());
            } catch (RuntimeException exception) {
                log.warn("Product list cache write failed; returning database result without caching", exception);
            }
        }
        return response;
    }

    @Override
    public ProductResponseDto getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new CustomException(Messages.PRODUCT_NOT_FOUND, HttpStatus.NOT_FOUND));
        return includeCreatorName(product);
    }

    @Override
    public List<ProductResponseDto> searchProducts(String query) {
        List<Product> products = productRepository.searchProducts(query);
        if (products.isEmpty()) {
            throw new CustomException("No products found for query: " + query, HttpStatus.NOT_FOUND);
        }
        return includeCreatorNames(products);
    }

    @Override
    public List<ProductResponseDto> getProductsByCategory(String category) {
        List<Product> products = productRepository.findByCategory(category);
        if (products.isEmpty()) {
            throw new CustomException("No products found for category: " + category, HttpStatus.NOT_FOUND);
        }
        return includeCreatorNames(products);
    }

    @Override
    @Transactional
    public ProductResponseDto addProduct(ProductRequest productRequest, MultipartFile[] files) {
        try {
            if (productRequest.getCreatedBy() == null || productRequest.getCreatedBy() <= 0) {
                throw new CustomException("Creator user ID must be positive", HttpStatus.BAD_REQUEST);
            }

            Product product = new Product();
            product.setName(productRequest.getName());
            product.setDescription(productRequest.getDescription());
            product.setPrice(productRequest.getPrice());
            product.setStock(productRequest.getStock());
            product.setCategory(productRequest.getCategory());
            product.setCreatedBy(productRequest.getCreatedBy());
            product.setNpkRatio(productRequest.getNpkRatio());
            product.setWeight(productRequest.getWeight());
            product.setOrganic(productRequest.getOrganic());
            product.setFeatured(productRequest.getFeatured());

            // Save product first to get ID
            Product savedProduct = productRepository.save(product);
            Long productId = savedProduct.getId();
            log.info("Product created with ID: {}", productId);

            // Upload every product image through image-storage-service and store its public URL.
            List<String> imageUrls = new ArrayList<>();
            log.info("Received {} files for upload", files != null ? files.length : 0);
            
            if (files != null && files.length > 0) {
                for (int i = 0; i < files.length; i++) {
                    MultipartFile file = files[i];
                    if (file == null || file.isEmpty()) continue;

                    String contentType = file.getContentType();
                    if (contentType == null || !contentType.startsWith("image/")) {
                        throw new CustomException("File " + i + " must be an image", HttpStatus.BAD_REQUEST);
                    }

                    if (file.getSize() > 5 * 1024 * 1024) {
                        throw new CustomException("File " + i + " exceeds 5MB limit", HttpStatus.BAD_REQUEST);
                    }

                    Map<String, String> uploadResponse = imageStorageClient.uploadImage(file);
                    log.info("Image storage service response: {}", uploadResponse);
                    if (uploadResponse == null) {
                        throw new CustomException("Image storage service returned an empty response",
                                HttpStatus.BAD_GATEWAY);
                    }
                    String imageUrl = uploadResponse.get("url");
                    if (imageUrl == null || imageUrl.isBlank()) {
                        throw new CustomException("Image storage service did not return an image URL",
                                HttpStatus.BAD_GATEWAY);
                    }
                    imageUrls.add(imageUrl);
                    log.info("Uploaded product image {} to image storage service", i);
                }
            }

            // Use provided imageUrls from request if no files uploaded
            if ((productRequest.getImageUrls() != null && !productRequest.getImageUrls().isEmpty()) && imageUrls.isEmpty()) {
                imageUrls = productRequest.getImageUrls();
            }

            if (!imageUrls.isEmpty()) {
                savedProduct.setImageUrl(String.join(",", imageUrls));
                savedProduct = productRepository.save(savedProduct);
            }

            log.info("Product saved successfully with ID: {}", savedProduct.getId());
            ProductResponseDto response = includeCreatorName(savedProduct);
            evictAllProductsCacheAfterCommit();
            return response;
        } catch (CustomException ce) {
            log.info("Custom exception occurred: {}", ce.getMessage());
            throw ce;
            } catch (Exception e) {
            log.error("Error adding product", e);
            throw new CustomException("Failed to add product: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public ProductResponseDto updateStock(Long id, Integer stock) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new CustomException(Messages.PRODUCT_NOT_FOUND + " with id: " + id, HttpStatus.NOT_FOUND));

        product.setStock(stock);
        Product updatedProduct = productRepository.save(product);
        evictAllProductsCacheAfterCommit();
        return includeCreatorName(updatedProduct);
    }

    @Override
    @Transactional
    public ProductResponseDto decrementStock(Long id, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new CustomException("Quantity must be greater than zero", HttpStatus.BAD_REQUEST);
        }
        if (productRepository.decrementStock(id, quantity) == 0) {
            if (!productRepository.existsById(id)) {
                throw new CustomException(Messages.PRODUCT_NOT_FOUND + " with id: " + id, HttpStatus.NOT_FOUND);
            }
            throw new CustomException("Insufficient stock for product " + id, HttpStatus.CONFLICT);
        }
        ProductResponseDto response = includeCreatorName(productRepository.findById(id).orElseThrow());
        evictAllProductsCacheAfterCommit();
        return response;
    }

    @Override
    @Transactional
    public ProductResponseDto toggleLike(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new CustomException(Messages.PRODUCT_NOT_FOUND + " with id: " + id, HttpStatus.NOT_FOUND));
        product.setLiked(!Boolean.TRUE.equals(product.getLiked()));
        ProductResponseDto response = includeCreatorName(productRepository.save(product));
        evictAllProductsCacheAfterCommit();
        return response;
    }

    @Override
    @Transactional
    public void deleteProduct(Long id, Long requesterId, boolean admin) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new CustomException(Messages.PRODUCT_NOT_FOUND, HttpStatus.NOT_FOUND));
        if (!admin && !requesterId.equals(product.getCreatedBy())) {
            throw new CustomException("You can only delete products you created", HttpStatus.FORBIDDEN);
        }
        productRepository.delete(product);
        evictAllProductsCacheAfterCommit();
    }

    private void evictAllProductsCacheAfterCommit() {
        Runnable evict = () -> {
            org.springframework.cache.Cache cache = cacheManager.getCache("products-all");
            if (cache != null) {
                try {
                    cache.evict("products:all:v1");
                    log.info("Evicted product list cache after product data changed");
                } catch (RuntimeException exception) {
                    log.warn("Product list cache eviction failed; stale data may remain until the 2-minute TTL expires",
                            exception);
                }
            } else {
                log.warn("Product list cache 'products-all' is not configured; nothing to evict");
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            log.debug("Product list cache eviction scheduled after transaction commit");
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict.run();
                }
            });
        } else {
            evict.run();
        }
    }

    private List<ProductResponseDto> includeCreatorNames(List<Product> products) {
        List<Long> creatorIds = products.stream()
                .map(Product::getCreatedBy)
                .filter(id -> id != null)
                .distinct()
                .toList();
        Map<Long, String> creatorNames = authClient.getUserNames(creatorIds).stream()
                .collect(Collectors.toMap(
                        AuthClient.UserName::userId,
                        AuthClient.UserName::name,
                        (first, ignored) -> first));
        products.forEach(product -> product.setCreatedByName(creatorNames.get(product.getCreatedBy())));
        return products.stream().map(productMapper::toDto).collect(Collectors.toList());
    }

    private ProductResponseDto includeCreatorName(Product product) {
        return includeCreatorNames(List.of(product)).get(0);
    }

}
