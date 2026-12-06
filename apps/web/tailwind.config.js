/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        field: {
          DEFAULT: "#1c3a2e",
          deep: "#102119",
        },
        paper: {
          DEFAULT: "#f4f0e6",
          dark: "#e6dfd0",
        },
        ink: "#1c1915",
        clay: "#c24d26",
        brass: "#8a6430",
      },
      fontFamily: {
        display: ["Newsreader", "Palatino Linotype", "Palatino", "serif"],
        sans: ["Figtree", "Segoe UI", "sans-serif"],
      },
    },
  },
  plugins: [],
};
