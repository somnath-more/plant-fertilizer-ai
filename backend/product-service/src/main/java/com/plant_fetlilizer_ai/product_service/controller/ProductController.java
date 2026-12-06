package com.plant_fetlilizer_ai.product_service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.plant_fetlilizer_ai.product_service.client.AuthClient;
import com.plant_fetlilizer_ai.product_service.constants.Messages;
import com.plant_fetlilizer_ai.product_service.dto.ProductRequest;
import com.plant_fetlilizer_ai.product_service.dto.ProductResponseDto;
import com.plant_fetlilizer_ai.product_service.exception.ApiResponse;
import com.plant_fetlilizer_ai.product_service.exception.CustomException;
import com.plant_fetlilizer_ai.product_service.service.ProductService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
@RestController
@RequestMapping("/api/v1/products")
@Slf4j
@AllArgsConstructor
public class ProductController {
    private final ProductService productService;
    private final ObjectMapper objectMapper;
    private final AuthClient authClient;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductResponseDto>>> getAllProducts() {
        log.info("get all products");
        List<ProductResponseDto> products = productService.getAllProducts();
        return ResponseEntity.ok(ApiResponse.success(Messages.PRODUCTS_RETRIEVED_SUCCESSFULLY, products, 200, null));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponseDto>> getProduct(@PathVariable Long id) {
        ProductResponseDto product = productService.getProductById(id);
        return ResponseEntity.ok(ApiResponse.success(Messages.PRODUCT_RETRIEVED_SUCCESSFULLY, product, 200, id));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<ProductResponseDto>>> searchProducts(@RequestParam String query) {
        List<ProductResponseDto> products = productService.searchProducts(query);
        return ResponseEntity.ok(ApiResponse.success(Messages.PRODUCTS_SEARCHED_SUCCESSFULLY, products, 200, query));
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<ApiResponse<List<ProductResponseDto>>> getProductsByCategory(@PathVariable String category) {
        List<ProductResponseDto> products = productService.getProductsByCategory(category);
        return ResponseEntity.ok(ApiResponse.success(Messages.PRODUCTS_BY_CATEGORY_RETRIEVED, products, 200, category));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponseDto>> addProduct(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam("productRequest") String productRequestJson,
            @RequestParam(value = "files", required = false) MultipartFile[] files
    ) {
        final ProductRequest productRequest;
        try {
            productRequest = objectMapper.readValue(productRequestJson, ProductRequest.class);
        } catch (JsonProcessingException e) {
            throw new CustomException("Invalid productRequest JSON: " + e.getOriginalMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        AuthClient.AuthenticatedUser currentUser = authClient.getAuthenticatedUser(authorization);
        productRequest.setCreatedBy(currentUser.userId());
        ProductResponseDto saved = productService.addProduct(productRequest, files);
        log.info("Product request: {}", productRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success(Messages.PRODUCT_CREATED_SUCCESSFULLY, saved, 201, saved.getId())
        );
    }

    @PutMapping("/{id}/stock")
    public ResponseEntity<ApiResponse<ProductResponseDto>> updateStock(@PathVariable Long id, @RequestParam Integer stock) {
        ProductResponseDto product = productService.updateStock(id, stock);
        return ResponseEntity.ok(ApiResponse.success(Messages.STOCK_UPDATED_SUCCESSFULLY, product, 200, id));
    }

    @PutMapping("/{id}/stock/decrement")
    public ResponseEntity<ApiResponse<ProductResponseDto>> decrementStock(@PathVariable Long id,
                                                                          @RequestParam Integer quantity) {
        ProductResponseDto product = productService.decrementStock(id, quantity);
        return ResponseEntity.ok(ApiResponse.success("Stock reduced successfully", product, 200, id));
    }

    @PutMapping("/{id}/like")
    public ResponseEntity<ApiResponse<ProductResponseDto>> toggleLike(@PathVariable Long id) {
        ProductResponseDto product = productService.toggleLike(id);
        return ResponseEntity.ok(ApiResponse.success("Product like updated", product, 200, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        AuthClient.AuthenticatedUser currentUser = authClient.getAuthenticatedUser(authorization);
        boolean admin = currentUser.roles().stream()
                .anyMatch(role -> "ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role));
        productService.deleteProduct(id, currentUser.userId(), admin);
        return ResponseEntity.ok(ApiResponse.success("Product deleted successfully", null, 200, id));
    }
}
