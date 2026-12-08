package edu.lab.cms.dto;

import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.*;

public final class CmsInput {
    private CmsInput() {}

    public static class Credentials {
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{3,32}", message = "用户名使用 3 至 32 位字母、数字或下划线")
        public String username;
        @NotNull @Size(min = 10, max = 128, message = "密码长度为 10 至 128 位")
        public String password;
    }

    public static class Roles {
        @NotEmpty @Size(max = 5)
        public List<@NotBlank @Size(max = 48) String> roles;
    }

    public static class CategoryForm {
        @Positive public Long parentId;
        @NotBlank @Size(max = 100) public String name;
        @NotBlank @Pattern(regexp = "[a-z0-9][a-z0-9-]{0,79}") public String slug;
        @NotNull @Min(0) @Max(1000000) public Integer sortOrder;
        @NotNull public Boolean enabled;
    }

    public static class ArticleForm {
        @NotNull @Positive public Long categoryId;
        @NotBlank @Size(max = 180) public String title;
        @NotBlank @Size(max = 65535) public String body;
        @PositiveOrZero public Integer version;
    }

    public static class Version {
        @NotNull @PositiveOrZero public Integer version;
    }

    public static class Review extends Version {
        @NotNull public Boolean approved;
        public Boolean publishNow;
    }

    public static class Item extends Version {
        @NotNull @Positive public Long id;
    }

    public static class Batch {
        @NotEmpty @Size(max = 50) public List<@NotNull @Valid Item> items;
    }
}
