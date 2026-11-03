package com.example.agentcs.servlet;

import com.example.agentcs.entity.User;
import com.example.agentcs.service.KbService;
import com.example.agentcs.util.Web;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;

/**
 * 知识库维护接口（管理员）。
 * 支持上传 .txt/.md 文件，也支持直接把文字粘进 textarea。
 * @MultipartConfig 是必须的，否则 getPart 会直接抛异常。
 */
@WebServlet("/api/kb/*")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 12 * 1024 * 1024)
public class KbApiServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = Web.currentUser(req);
        String ctx = req.getContextPath();
        if (!Web.isAdmin(user)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "只有管理员能维护知识库");
            return;
        }

        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            if ("/upload".equals(path)) {
                if (handleUpload(req, user)) {
                    resp.sendRedirect(ctx + "/kb?ok=1");
                } else {
                    resp.sendRedirect(ctx + "/kb?err=empty");
                }
            } else if ("/delete".equals(path)) {
                long id = Web.paramLong(req, "id", 0);
                if (id <= 0) {
                    resp.sendRedirect(ctx + "/kb?err=fail");
                    return;
                }
                KbService.delete(id);
                resp.sendRedirect(ctx + "/kb?ok=1");
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (IllegalStateException e) {
            // 上传文件超过 maxFileSize 时，容器抛 IllegalStateException
            resp.sendRedirect(ctx + "/kb?err=size");
        } catch (RuntimeException e) {
            getServletContext().log("知识库操作失败", e);
            resp.sendRedirect(ctx + "/kb?err=fail");
        }
    }

    /** @return false 表示内容为空 */
    private boolean handleUpload(HttpServletRequest req, User user) throws IOException, ServletException {
        String title = Web.param(req, "title", "");
        String category = Web.param(req, "category", "通用");
        String pasted = Web.param(req, "content", "");

        String fileName = null;
        String text = "";
        Part part = req.getPart("file");
        if (part != null && part.getSize() > 0) {
            fileName = part.getSubmittedFileName();
            if (fileName != null) {
                fileName = fileName.replaceAll(".*[/\\\\]", "");
            }
            text = Web.readAll(part.getInputStream());
        }
        if (text.trim().isEmpty()) {
            text = pasted;
        }
        if (text.trim().isEmpty()) {
            return false;
        }
        if (title.isEmpty()) {
            title = fileName == null ? "未命名文档" : fileName.replaceAll("\\.[^.]+$", "");
        }
        KbService.upload(title, category, fileName, text, user.getId());
        return true;
    }
}