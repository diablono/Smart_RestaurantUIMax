package controller.admin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import model.Users;
import service.UserService;
import java.util.List;

@WebServlet("/admin/accounts")
public class AdminAccountController extends HttpServlet {

    private final UserService userService = new UserService();
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        List<Users> staffAccounts = userService.getByRole("STAFF");
        request.setAttribute("staffAccounts", staffAccounts);
        request.getRequestDispatcher("/views/admin/accounts/admin-accounts.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String email = request.getParameter("email");

        try {
            userService.createStaffAccount(username, password, email);
            response.sendRedirect(request.getContextPath() + "/admin/accounts?success=created");
        } catch (IllegalArgumentException ex) {
            request.setAttribute("error", ex.getMessage());
            request.setAttribute("formUsername", username);
            request.setAttribute("formEmail", email);
            request.setAttribute("staffAccounts", userService.getByRole("STAFF"));
            request.getRequestDispatcher("/views/admin/accounts/admin-accounts.jsp").forward(request, response);
        }
    }
}
