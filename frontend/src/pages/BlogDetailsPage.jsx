import { useEffect, useState } from "react";
import { Alert, CircularProgress } from "@mui/material";
import { ArrowLeft, BookOpen, Eye, Heart, Trash2 } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import { deleteBlog, getBlogById, likeBlog } from "../services/api/blogService";
import { useUserStore } from "../store/useUserStore";

const getStoredUser = () => {
  try {
    return JSON.parse(localStorage.getItem("user") || "null");
  } catch {
    return null;
  }
};

const formatPublishedDate = (date) => {
  if (!date) return "Just now";
  return new Intl.DateTimeFormat("en", {
    day: "numeric",
    month: "short",
    year: "numeric",
  }).format(new Date(date));
};

const plainText = (value) => String(value || "").replace(/<[^>]*>/g, " ").trim();

const getContentBlocks = (content) => {
  try {
    const parsed = JSON.parse(content);
    if (Array.isArray(parsed.blocks)) return parsed.blocks;
  } catch {
    // Older blog content may be plain text rather than EditorJS JSON.
  }
  return [{ type: "paragraph", data: { text: content || "" } }];
};

const BlogContent = ({ content }) => (
  <div className="mt-8 space-y-5 font-inter text-base leading-8 text-gray-700">
    {getContentBlocks(content).map((block, index) => {
      const data = block?.data || {};
      if (block?.type === "header") {
        const Heading = Number(data.level) >= 3 ? "h3" : "h2";
        return (
          <Heading key={block.id || index} className="pt-3 font-poppins text-2xl font-bold text-gray-900">
            {plainText(data.text)}
          </Heading>
        );
      }

      if (block?.type === "list" && Array.isArray(data.items)) {
        const List = data.style === "ordered" ? "ol" : "ul";
        return (
          <List
            key={block.id || index}
            className={data.style === "ordered" ? "list-decimal space-y-2 pl-6" : "list-disc space-y-2 pl-6"}
          >
            {data.items.map((item, itemIndex) => (
              <li key={itemIndex}>{plainText(typeof item === "string" ? item : item?.content)}</li>
            ))}
          </List>
        );
      }

      if (block?.type === "embed") {
        return data.caption
          ? <p key={block.id || index} className="text-sm text-gray-500">{plainText(data.caption)}</p>
          : null;
      }

      return (
        <p key={block?.id || index}>
          {plainText(data.text || data.caption || "")}
        </p>
      );
    })}
  </div>
);

const BlogDetailsPage = () => {
  const { blogId } = useParams();
  const navigate = useNavigate();
  const user = useUserStore((state) => state.user);
  const currentUser = user || getStoredUser();
  const currentUserId = currentUser?.userId;
  const isAdmin = Array.isArray(currentUser?.roles)
    && currentUser.roles.some((role) => ["ADMIN", "ROLE_ADMIN"].includes(String(role).toUpperCase()));
  const [blog, setBlog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [deleteError, setDeleteError] = useState("");
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    let active = true;
    const loadBlog = async () => {
      setLoading(true);
      setBlog(null);
      setError("");
      const response = await getBlogById(blogId);
      if (!active) return;
      if (response.status && response.data) {
        setBlog(response.data);
      } else {
        setError(response.message || "Unable to load this blog.");
      }
      setLoading(false);
    };

    loadBlog();
    return () => {
      active = false;
    };
  }, [blogId]);

  const isLiked = currentUserId != null
    && blog?.likedBy?.some((userId) => String(userId) === String(currentUserId));
  const canDelete = blog && (
    isAdmin || (currentUserId != null && String(blog.publishedBy) === String(currentUserId))
  );

  const handleLike = async () => {
    if (!currentUserId) {
      setError("Please sign in to like this blog.");
      return;
    }
    const response = await likeBlog(blog.id, currentUserId);
    if (!response.status) {
      setError(response.message);
      return;
    }
    setBlog(response.data);
  };

  const handleDelete = async () => {
    if (!canDelete || deleting || !window.confirm(`Delete "${blog.title}"?`)) return;
    setDeleting(true);
    setDeleteError("");
    const response = await deleteBlog(blog.id);
    if (response.status) {
      navigate("/blog", { replace: true });
    } else {
      setDeleteError(response.message || "Failed to delete blog.");
      setDeleting(false);
    }
  };

  return (
    <main className="min-h-screen bg-gradient-to-br from-green-50 via-white to-emerald-50 px-5 py-10">
      <div className="mx-auto max-w-4xl">
        <button
          type="button"
          onClick={() => navigate("/blog")}
          className="mb-6 inline-flex items-center gap-2 font-semibold text-green-700 hover:text-green-900"
        >
          <ArrowLeft size={19} /> Back to blogs
        </button>

        {loading && <div className="flex justify-center py-24"><CircularProgress color="success" /></div>}
        {!loading && error && !blog && <Alert severity="error">{error}</Alert>}
        {!loading && blog && (
          <article className="overflow-hidden rounded-3xl border border-green-100 bg-white shadow-xl">
            {blog.imageUrl && (
              <img
                src={blog.imageUrl.split(",")[0]}
                alt={blog.title}
                className="max-h-[460px] w-full object-cover"
              />
            )}
            <div className="p-6 sm:p-10">
              {canDelete && (
                <div className="mb-5 flex justify-end">
                  <button
                    type="button"
                    onClick={handleDelete}
                    disabled={deleting}
                    aria-label="Delete blog"
                    className="inline-flex items-center gap-2 rounded-lg border border-red-200 bg-white px-4 py-2 font-semibold text-red-600 transition hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-60"
                  >
                    <Trash2 size={18} />
                    {deleting ? "Deleting..." : "Delete blog"}
                  </button>
                </div>
              )}
              {deleteError && <Alert severity="error" className="mb-5">{deleteError}</Alert>}
              {error && <Alert severity="error" className="mb-5">{error}</Alert>}
              <div className="mb-5 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-gray-500">
                <span className="rounded-full bg-green-100 px-3 py-1 font-semibold text-green-800">
                  {blog.category}
                </span>
                <span>By {blog.author || "Garden Team"}</span>
                {blog.publishedByName && <span>Published by {blog.publishedByName}</span>}
                <span>{formatPublishedDate(blog.publishedAt || blog.createdAt)}</span>
                <span>{blog.readTime || "1 min read"}</span>
              </div>

              <h1 className="font-poppins text-3xl font-extrabold leading-tight text-gray-950 sm:text-4xl">
                {blog.title}
              </h1>
              {blog.excerpt && (
                <p className="mt-5 border-b border-gray-100 pb-6 font-inter text-lg leading-8 text-gray-600">
                  {blog.excerpt}
                </p>
              )}

              <div className="mt-5 flex items-center gap-5 text-sm text-gray-500">
                <span className="inline-flex items-center gap-1"><Eye size={16} /> {blog.views || 0}</span>
                <button
                  type="button"
                  onClick={handleLike}
                  disabled={!currentUserId}
                  aria-pressed={Boolean(isLiked)}
                  aria-label={isLiked ? "Unlike blog" : "Like blog"}
                  className={`inline-flex items-center gap-1 hover:text-rose-600 disabled:cursor-not-allowed ${isLiked ? "text-rose-600" : ""}`}
                >
                  <Heart size={16} fill={isLiked ? "currentColor" : "none"} />
                  {blog.likes || 0}
                </button>
              </div>

              {blog.content ? (
                <BlogContent content={blog.content} />
              ) : (
                <div className="mt-8 flex items-center gap-3 text-gray-500">
                  <BookOpen size={20} /> No article content is available.
                </div>
              )}
            </div>
          </article>
        )}
      </div>
    </main>
  );
};

export default BlogDetailsPage;
