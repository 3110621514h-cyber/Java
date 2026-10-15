package com.example;

import com.example.entity.User;
import com.example.mapper.UserMapper;
import com.example.entity.ProductTrace;
import com.example.mapper.BusinessMapper;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/** 将 demo4 的 HelloResource 改造成 MyBatis 用户查询接口。 */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class HelloResource {
    @GET
    @Path("hello-world")
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return "MyBatis query service is running";
    }

    /** GET /users，支持可选的 username 模糊查询。 */
    @GET
    @Path("users")
    public List<UserView> users(@QueryParam("username") String username) {
        try (var session = MyBatisSessionFactory.get().openSession()) {
            UserMapper mapper = session.getMapper(UserMapper.class);
            List<User> users = username == null || username.isBlank()
                    ? mapper.findAll()
                    : mapper.findByUsernameLike(username.trim());
            return users.stream().map(UserView::from).collect(Collectors.toList());
        }
    }

    @GET
    @Path("product-trace")
    public List<ProductTrace> productTrace(@QueryParam("productId") Integer productId) {
        try (var session = MyBatisSessionFactory.get().openSession()) {
            return session.getMapper(BusinessMapper.class).findProductTrace(productId);
        }
    }

    @GET
    @Path("supplier-trace")
    public List<ProductTrace> supplierTrace(@QueryParam("supplierId") Integer supplierId) {
        try (var session = MyBatisSessionFactory.get().openSession()) {
            return session.getMapper(BusinessMapper.class).findSupplierTrace(supplierId);
        }
    }

    /** Public fields intentionally omit the password stored on User. */
    public record UserView(Integer id, String username, String email, Date createTime, Date updateTime) {
        private static UserView from(User user) {
            return new UserView(user.getId(), user.getUsername(), user.getEmail(),
                    user.getCreateTime(), user.getUpdateTime());
        }
    }
}
