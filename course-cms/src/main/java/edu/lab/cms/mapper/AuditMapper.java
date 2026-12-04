package edu.lab.cms.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;

public interface AuditMapper {
    @Insert("INSERT INTO cms_operation_log(actor_id,action_code,target_type,target_id,outcome,request_id) " +
            "VALUES(#{actor},#{action},#{type},#{id},#{outcome},#{request})")
    int add(@Param("actor") Long actor, @Param("action") String action, @Param("type") String type,
            @Param("id") Long id, @Param("outcome") String outcome, @Param("request") String request);

    String FILTER = "<where><if test='actor != null'>l.actor_id=#{actor}</if>" +
            "<if test='action != null'> AND l.action_code=#{action}</if>" +
            "<if test='from != null'> AND l.created_at &gt;= #{from}</if>" +
            "<if test='until != null'> AND l.created_at &lt; #{until}</if></where>";

    @Select("<script>SELECT COUNT(*) FROM cms_operation_log l " + FILTER + "</script>")
    long count(@Param("actor") Long actor, @Param("action") String action, @Param("from") String from,
               @Param("until") String until);

    @Select("<script>SELECT l.id,l.actor_id AS actorId,u.username,l.action_code AS action,l.target_type AS targetType," +
            "l.target_id AS targetId,l.outcome,l.request_id AS requestId,CAST(l.created_at AS CHAR) AS createdAt " +
            "FROM cms_operation_log l LEFT JOIN cms_user u ON u.id=l.actor_id " + FILTER +
            " ORDER BY l.id DESC LIMIT #{size} OFFSET #{offset}</script>")
    List<Map<String, Object>> list(@Param("actor") Long actor, @Param("action") String action, @Param("from") String from,
                                   @Param("until") String until, @Param("size") int size, @Param("offset") long offset);
}
