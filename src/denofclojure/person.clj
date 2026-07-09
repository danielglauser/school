(ns denofclojure.person
  (:require [denofclojure.course :as course]
            [malli.core :as malli]
            [malli.generator :as malli-gen]
            [malli.util :as mu]))

(def Person
  [:map
   [:id :string]
   [:name :string]
   [:age [:int {:min 0 :max 125}]]])

(def Student
  (mu/merge
   #'Person
   [:map
    [:registered-courses [:vector #'course/CourseInstance]]]))

(def Teacher
  (mu/merge
   #'Person
   [:map
    [:teaching [:vector #'course/CourseInstance]]]))
