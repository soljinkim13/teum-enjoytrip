package com.teum.controller;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
@WebFilter("/*")
public final class SecurityFilter implements Filter {
  public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)throws IOException,ServletException{
    HttpServletRequest req=(HttpServletRequest)request;HttpServletResponse res=(HttpServletResponse)response;
    res.setHeader("X-Content-Type-Options","nosniff");res.setHeader("Referrer-Policy","strict-origin-when-cross-origin");
    res.setHeader("X-Frame-Options","SAMEORIGIN");
    if(req.getRequestURI().endsWith("/reset-password.html"))res.setHeader("Referrer-Policy","no-referrer");
    if(req.getRequestURI().contains("/WEB-INF/")||req.getRequestURI().contains("/META-INF/")){res.sendError(404);return;}
    chain.doFilter(request,response);
  }
}
