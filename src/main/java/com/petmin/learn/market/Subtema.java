package com.petmin.learn.market;
import com.petmin.learn.entity.Tema;
import jakarta.persistence.*;
@Entity @Table(name="subtemas", uniqueConstraints=@UniqueConstraint(columnNames={"tema_id","nombre"}))
public class Subtema {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=120) private String nombre;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="tema_id") private Tema tema;
 protected Subtema(){}
 public Subtema(String nombre,Tema tema){this.nombre=nombre;this.tema=tema;}
 public Long getId(){return id;} public String getNombre(){return nombre;} public Tema getTema(){return tema;}
}
