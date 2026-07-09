(ns denofclojure.course
  (:require [denofclojure.schema :as schema]
            [malli.generator :as malli-gen]))

(defn get-course-catalog
  "Callable entry point to the application."
  []
  (let [courses (malli-gen/generate schema/CourseCatalog)]
    courses))
