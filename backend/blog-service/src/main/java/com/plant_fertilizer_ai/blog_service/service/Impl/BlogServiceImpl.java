package com.plant_fertilizer_ai.blog_service.service.Impl;

import com.plant_fertilizer_ai.blog_service.constants.Messages;
import com.plant_fertilizer_ai.blog_service.client.AuthClient;
import com.plant_fertilizer_ai.blog_service.dto.BlogDto;
import com.plant_fertilizer_ai.blog_service.exception.CustomException;
import com.plant_fertilizer_ai.blog_service.model.Blog;
import com.plant_fertilizer_ai.blog_service.repository.BlogRepository;
import com.plant_fertilizer_ai.blog_service.service.BlogService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {

    private final BlogRepository blogRepository;
    private final AuthClient authClient;

    @Override
    public List<Blog> getAllPublishedBlogs(String category) {
        if (category == null || category.isBlank()) {
            return includePublisherNames(blogRepository.findByPublishedTrueOrderByPublishedAtDesc());
        }
        return includePublisherNames(
                blogRepository.findByCategoryIgnoreCaseAndPublishedTrueOrderByPublishedAtDesc(category.trim()));
    }

    @Override
    public List<Blog> getStaffPicks(String sort, int limit) {
        PageRequest pageRequest = PageRequest.of(0, limit);
        if ("likes".equalsIgnoreCase(sort)) {
            return includePublisherNames(
                    blogRepository.findByPublishedTrueOrderByLikesDescPublishedAtDesc(pageRequest));
        }
        return includePublisherNames(
                blogRepository.findByPublishedTrueOrderByViewsDescPublishedAtDesc(pageRequest));
    }
    public Blog getBlogById(Long id) {
        Blog blog= blogRepository.findById(id).orElseThrow(() -> new CustomException(Messages.BLOG_NOT_FOUND, HttpStatus.NOT_FOUND));


        // utc time zone logging
        System.out.println("Blog retrieved at UTC time: " + LocalDateTime.now() + " and blog published at UTC time: " + blog.getPublishedAt());
        System.out.println("Blog retrieved at UTC time: " + LocalDateTime.now() + " and blog published at UTC time: " + blog.getPublishedAt());
//        // using withNanoOfSecond to remove milliseconds for comparison
        System.out.println("Blog retrieved at UTC time: " + LocalDateTime.now().withNano(0) + " and blog published at UTC time: " + blog.getPublishedAt().withNano(0));
        // crated at local date time ,
        blog.setCreatedAt(blog.getCreatedAt().withNano(0));
        blog.setUpdatedAt(blog.getUpdatedAt().withNano(0));
        return blog;


    }

    @Override
    @Transactional
    public Blog incrementViews(Long id) {
        Blog blog = getBlogById(id);
        blog.setViews((blog.getViews() == null ? 0 : blog.getViews()) + 1);
        return includePublisherName(blogRepository.save(blog));
    }

    @Override
    @Transactional
    public Blog incrementLikes(Long id, Long userId) {
        if (userId == null || userId <= 0) {
            throw new CustomException("A valid user ID is required to like a blog", HttpStatus.BAD_REQUEST);
        }
        Blog blog = getBlogById(id);
        if (blog.getLikedBy() == null) {
            blog.setLikedBy(new HashSet<>());
        }
        if (blog.getLikedBy().add(userId)) {
            blog.setLikes((blog.getLikes() == null ? 0 : blog.getLikes()) + 1);
        }
        return includePublisherName(blogRepository.save(blog));
    }

    @Override
    @Transactional
    public Blog createBlog(BlogDto blogRequest) {
        Blog blog = new Blog();
        blog.setTitle(blogRequest.getTitle().trim());
        blog.setExcerpt(blogRequest.getExcerpt());
        blog.setContent(blogRequest.getContent());
        blog.setCategory(blogRequest.getCategory().trim());
        blog.setPublishedBy(blogRequest.getPublishedBy());
        blog.setImageUrl(blogRequest.getImageUrl());
        blog.setReadTime(blogRequest.getReadTime());
        blog.setPublished(Boolean.TRUE.equals(blogRequest.getPublished()));
        blog.setViews(0);
        blog.setLikes(0);

        if (blog.getPublished()) {
            blog.setPublishedAt(LocalDateTime.now());
        }
        return includePublisherName(blogRepository.save(blog));
    }

    @Override
    @Transactional
    public Blog updateBlog(Long id, Blog blogDetails) {
        Blog blog = getBlogById(id);
        blog.setTitle(blogDetails.getTitle());
        blog.setExcerpt(blogDetails.getExcerpt());
        blog.setContent(blogDetails.getContent());
        blog.setCategory(blogDetails.getCategory());
        blog.setImageUrl(blogDetails.getImageUrl());
        blog.setReadTime(blogDetails.getReadTime());
        blog.setPublished(blogDetails.getPublished());

        if (blogDetails.getPublished() && blog.getPublishedAt() == null) {
            blog.setPublishedAt(LocalDateTime.now());
        }

        return includePublisherName(blogRepository.save(blog));
    }

    @Override
    @Transactional
    public void deleteBlog(Long id, Long requesterId, boolean admin) {
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new CustomException(Messages.BLOG_NOT_FOUND, HttpStatus.NOT_FOUND));
        if (!admin && !Objects.equals(requesterId, blog.getPublishedBy())) {
            throw new CustomException("You can only delete blogs you published", HttpStatus.FORBIDDEN);
        }
        blogRepository.delete(blog);
    }

    // Fetch Blog By User
    @Override
    public List<Blog> getBlogsByUser(Long userId) {
        return List.of();
    }





    private List<Blog> includePublisherNames(List<Blog> blogs) {
        List<Long> publisherIds = blogs.stream()
                .map(Blog::getPublishedBy)
                .filter(id -> id != null)
                .distinct()
                .toList();
        Map<Long, String> publisherNames = authClient.getUserNames(publisherIds).stream()
                .collect(Collectors.toMap(
                        AuthClient.UserName::userId,
                        AuthClient.UserName::name,
                        (first, ignored) -> first));
        blogs.forEach(blog -> blog.setPublishedByName(publisherNames.get(blog.getPublishedBy())));
        return blogs;
    }

    private Blog includePublisherName(Blog blog) {
        return includePublisherNames(List.of(blog)).get(0);
    }
}
