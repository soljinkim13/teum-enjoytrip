package com.teum.controller;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
@WebServlet("*.html")
public final class PageServlet extends HttpServlet {
  private static final Set<String> PAGES=Set.of("index","explore","place","detail","result","saved","login","signup","mypage","onboarding","reset-password");
  protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
    String path=req.getServletPath();String page=path.startsWith("/")&&path.endsWith(".html")?path.substring(1,path.length()-5):"";
    if(!PAGES.contains(page)){res.sendError(404);return;}
    res.setHeader("Cache-Control","no-store");req.getRequestDispatcher("/WEB-INF/views/"+page+".jsp").forward(req,res);
  }
}
