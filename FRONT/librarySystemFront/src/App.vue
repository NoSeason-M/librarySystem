<script setup lang="ts">
import AnnouncementPopup from './components/AnnouncementPopup.vue'
import ReservationReadyPopup from './components/ReservationReadyPopup.vue'
import NotifDetailPopup from './components/NotifDetailPopup.vue'
</script>

<template>
  <router-view />
  <ReservationReadyPopup />
  <AnnouncementPopup />
  <NotifDetailPopup />
</template>
