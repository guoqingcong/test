<script setup lang="ts">
// 顶层应用入口：使用路由视图来渲染子路由组件
</script>

<template>
  <router-view />
</template>

<style scoped>
/* 在这里可以添加组件的样式 */
</style>

<style scoped>
/* 全局重置：去除浏览器默认边距，确保全屏布局正常 */
body, html {
  margin: 0;
  padding: 0;
  height: 100%;
  width: 100%;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', '微软雅黑', Arial, sans-serif;
}
#app {
  height: 100%;
}
</style>