<script setup>
import PlaceholderPanel from '@/components/PlaceholderPanel.vue'
</script>

<template>
  <PlaceholderPanel
    title="权限配置"
    description="维护角色与权限点的对应关系，该页面仅超级管理员可见。"
    empty-text="暂无权限配置"
    hint="当前后端尚未提供权限配置接口，页面、菜单与角色访问控制已就绪。"
  />
</template>
