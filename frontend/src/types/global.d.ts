declare module '*.svg' {
  const url: string
  export default url
}

interface ImportMeta {
  env: {
    BASE_URL: string
    VITE_API_HOST: string
  }
}
