package com.bx.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bx.entity.Message;
import com.bx.vo.ConversationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 私信 Mapper
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {

    /**
     * 会话列表（一条聚合 SQL）：
     * 1) 子查询按 peer_id 分组取每个会话最新消息 id —— id 自增，MAX(id) 即最新一条，
     *    比 MAX(create_time) 稳（同秒多条时 create_time 相同，id 仍区分先后）
     * 2) LEFT JOIN 批量统计对方发给我的未读数（GROUP BY from_user_id 一次算完，无 N+1）
     * 3) 关联 user 表补对方昵称/头像
     *
     * 为什么用 IF 归一化：会话是双向的，"我发给某人的"和"某人发给我的"属于同一会话。
     * IF(from_user_id = userId, to_user_id, from_user_id) 把每条消息都归一化成
     * "对方 id"，这样无论我在消息里是发送方还是接收方，同两个人的消息都会落到
     * 同一个 peer_id 分组里，会话去重由 GROUP BY 一次性完成。
     */
    @Select("""
            SELECT
                peer.peer_id          AS peerId,
                u.nickname            AS peerNickname,
                u.avatar              AS peerAvatar,
                m.content             AS lastContent,
                m.create_time         AS lastCreateTime,
                m.id                  AS lastMsgId,
                IFNULL(unread.cnt, 0) AS unreadCount
            FROM (
                SELECT MAX(id) AS last_msg_id,
                       IF(from_user_id = #{userId}, to_user_id, from_user_id) AS peer_id
                FROM message
                WHERE from_user_id = #{userId} OR to_user_id = #{userId}
                GROUP BY IF(from_user_id = #{userId}, to_user_id, from_user_id)
            ) peer
            JOIN message m ON m.id = peer.last_msg_id
            JOIN `user` u ON u.id = peer.peer_id
            LEFT JOIN (
                SELECT from_user_id, COUNT(*) AS cnt
                FROM message
                WHERE to_user_id = #{userId} AND is_read = 0
                GROUP BY from_user_id
            ) unread ON unread.from_user_id = peer.peer_id
            ORDER BY m.create_time DESC, m.id DESC
            """)
    Page<ConversationVO> selectConversations(Page<?> page, @Param("userId") Long userId);

    /** 标记对方发给我的消息为已读（只更新未读，避免重复写） */
    @Update("UPDATE message SET is_read = 1 " +
            "WHERE to_user_id = #{userId} AND from_user_id = #{otherUserId} AND is_read = 0")
    int markRead(@Param("userId") Long userId, @Param("otherUserId") Long otherUserId);

    /** 我的未读消息总数（轻量，前端轮询用；未关联其他表） */
    @Select("SELECT COUNT(*) FROM message WHERE to_user_id = #{userId} AND is_read = 0")
    long countUnread(@Param("userId") Long userId);
}
